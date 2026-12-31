from __future__ import annotations

import hashlib
import io
import json
import re
import shutil
import sqlite3
import urllib.parse
import urllib.request
from collections import Counter
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timezone
from pathlib import Path

from PIL import Image

RUCINEMA_ACTORS_DB = Path(r"C:\_CODE\Android\RuCinema\releases\actors.db")
RUCINEMA_CATALOG_DB = Path(r"C:\_CODE\Android\RuCinema\releases\rucinema_catalog.db")
OUT_ACTORS_DB = Path(r"c:\_CODE\Android\RuSmotrim\releases\actors.db")
OUT_ASSETS_DB = Path(r"c:\_CODE\Android\RuSmotrim\app\src\main\assets\actors.db")

TMDB_KEY = "4ef0d7355d9ffb5151e987764708ce96"

CURATED_SMOTRIM_PERSONS = [
    "Василий Шукшин", "Сергей Маковецкий", "Клара Румянова", "Надежда Румянцева",
    "Виктор Павлов", "Михаил Ефремов", "Пётр Фёдоров", "Людмила Артемьева",
    "Анна Каменкова", "Даниил Спиваковский", "Алексей Макаров", "Георгий Вицин",
    "Евгений Моргунов", "Николай Караченцов", "Олег Даль", "Юрий Яковлев",
    "Андрей Мягков", "Ирина Муравьёва", "Вера Алентова", "Владимир Меньшов",
    "Эльдар Рязанов", "Леонид Гайдай", "Георгий Данелия", "Андрей Тарковский",
    "Сергей Бондарчук", "Маргарита Терехова", "Вениамин Смехов", "Валентин Гафт",
    "Игорь Костолевский", "Александр Ширвиндт", "Михаил Державин", "Светлана Немоляева",
    "Александр Калягин", "Армен Джигарханян", "Зиновий Гердт", "Ролан Быков",
    "Сергей Бодров", "Алексей Балабанов", "Виктор Сухоруков", "Сергей Гармаш",
    "Чулпан Хаматова", "Екатерина Гусева", "Дмитрий Певцов", "Алексей Гуськов",
    "Мария Миронова", "Юра Борисов", "Иван Янковский", "Сергей Бурунов",
    "Андрей Малахов", "Дарья Златопольская", "Николай Цискаридзе", "Сати Спивакова",
    "Владимир Спиваков", "Юрий Башмет", "Валерий Гергиев", "Денис Мацуев",
    "Михаил Швыдкой", "Михаил Пиотровский", "Татьяна Черниговская", "Павел Любимцев",
    "Борис Крюк", "Борис Корчевников", "Александр Мясников", "Сергей Агапкин",
    "Владимир Соловьёв", "Дмитрий Киселёв", "Евгений Попов", "Ольга Скабеева",
    "Фёдор Бондарчук", "Константин Эрнст", "Никита Кологривый", "Александр Петров",
    "Данила Козловский", "Светлана Ходченкова", "Юлия Пересильд", "Ирина Пегова",
    "Мария Аронова", "Елена Яковлева", "Сергей Шакуров", "Александр Домогаров",
    "Владимир Вдовиченков", "Евгений Цыганов", "Павел Деревянко", "Гоша Куценко",
]


def norm_key(raw: str) -> str:
    s = raw.strip().lower().replace("ё", "е")
    s = re.sub(r"['’`ʻʼ]", "", s)
    s = re.sub(r"[^\w\s]", " ", s, flags=re.UNICODE)
    return re.sub(r"\s+", " ", s).strip()


def to_webp_96(raw_bytes: bytes) -> bytes | None:
    try:
        im = Image.open(io.BytesIO(raw_bytes)).convert("RGB")
        w, h = im.size
        if w < 40 or h < 40:
            return None
        side = min(w, h)
        left = (w - side) // 2
        # Top-biased crop so human head/face stays centered
        top = max(0, int((h - side) * 0.14)) if h > w else 0
        im = im.crop((left, top, left + side, top + side)).resize((96, 96), Image.Resampling.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, format="WEBP", quality=72, method=4)
        out = buf.getvalue()
        return out if len(out) > 250 else None
    except Exception:
        return None


def fetch_url_bytes(url: str, timeout: float = 6.0) -> bytes | None:
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "RuSmotrim/1.0 (https://github.com/SaidAuita/RuSmotrim)"})
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            if resp.status == 200:
                return resp.read()
    except Exception:
        return None
    return None


def fetch_tmdb_portrait(display_name: str, target_key: str) -> bytes | None:
    q = urllib.parse.quote(display_name)
    url = f"http://lampa.byskaz.ru/tmdb/api/3/search/person?api_key={TMDB_KEY}&language=ru-RU&query={q}"
    raw = fetch_url_bytes(url, timeout=5.0)
    if not raw:
        return None
    try:
        data = json.loads(raw.decode("utf-8"))
        t_parts = target_key.split()
        for item in data.get("results") or []:
            pp = (item.get("profile_path") or "").strip()
            if not pp.startswith("/"):
                continue
            cand_name = norm_key(item.get("name") or "")
            orig_name = norm_key(item.get("original_name") or "")
            if cand_name == target_key or orig_name == target_key or (
                len(t_parts) == 2 and len(cand_name.split()) == 2 and
                cand_name.split()[0][:4] == t_parts[0][:4] and cand_name.split()[1] == t_parts[1]
            ):
                img = fetch_url_bytes(f"http://nl.imagetmdb.com/t/p/w185{pp}", timeout=5.0)
                if img:
                    w = to_webp_96(img)
                    if w:
                        return w
    except Exception:
        pass
    return None


def fetch_wikipedia_portrait(display_name: str) -> bytes | None:
    params = urllib.parse.urlencode({
        "action": "query",
        "titles": display_name,
        "prop": "pageimages",
        "pithumbsize": "220",
        "redirects": "1",
        "format": "json",
    })
    raw = fetch_url_bytes(f"https://ru.wikipedia.org/w/api.php?{params}", timeout=6.0)
    if not raw:
        return None
    try:
        data = json.loads(raw.decode("utf-8"))
        pages = (data.get("query") or {}).get("pages") or {}
        for p in pages.values():
            src = ((p.get("thumbnail") or {}).get("source") or "").strip()
            if src.startswith("http") and not src.lower().endswith(".svg") and ".svg." not in src.lower():
                img = fetch_url_bytes(src, timeout=6.0)
                if img:
                    w = to_webp_96(img)
                    if w:
                        return w
    except Exception:
        pass
    return None


def fetch_smotrim_graphql_persons() -> dict[str, tuple[str, str]]:
    """Returns norm_key -> (display_name, image_url) from popular & cinema/culture brands on Smotrim."""
    found: dict[str, tuple[str, str]] = {}

    def gql(op: str, query: str, vars_obj: dict) -> dict:
        vj = json.dumps(vars_obj, separators=(",", ":"), ensure_ascii=False)
        b_md5 = hashlib.md5(query.encode("utf-8")).hexdigest()
        v_md5 = hashlib.md5(vj.encode("utf-8")).hexdigest()
        u = f"https://apis.smotrim.ru/graphql?page={op}&body={b_md5}&vars={v_md5}"
        payload = json.dumps({"operationName": op, "variables": vars_obj, "query": query}, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
        req = urllib.request.Request(u, data=payload, headers={
            "Content-Type": "application/json", "User-Agent": "Mozilla/5.0",
            "Origin": "https://smotrim.ru", "Referer": "https://smotrim.ru/",
        })
        with urllib.request.urlopen(req, timeout=10) as r:
            return json.loads(r.read().decode("utf-8"))

    q = """
    query FetchBrandPersons($typeId: Int, $page: Int = 1) {
      brands(type_id: $typeId, first: 30, page: $page) {
        data {
          personsPaginate(first: 10, page: 1) {
            data {
              person {
                name surname
                getAvatar { presets { name link } }
                images(presets: [Small, Medium]) { presets { name link } }
              }
            }
          }
        }
      }
    }
    """
    for type_id in (1, 3, 4, 6, 7):
        try:
            res = gql("FetchBrandPersons", q, {"typeId": type_id, "page": 1})
            for b in ((res.get("data") or {}).get("brands") or {}).get("data") or []:
                for item in ((b.get("personsPaginate") or {}).get("data")) or []:
                    p = item.get("person") or {}
                    nm = (p.get("name") or "").strip()
                    sn = (p.get("surname") or "").strip()
                    if not nm or not sn:
                        continue
                    disp = f"{nm} {sn}"
                    k = norm_key(disp)
                    if k in found:
                        continue
                    link = ""
                    av = (p.get("getAvatar") or {}).get("presets") or []
                    for pr in av:
                        if pr.get("link"):
                            link = pr["link"]
                            break
                    if not link:
                        for img_obj in (p.get("images") or []):
                            for pr in (img_obj.get("presets") or []):
                                if pr.get("link"):
                                    link = pr["link"]
                                    break
                            if link:
                                break
                    if link:
                        found[k] = (disp, link)
        except Exception:
            pass
    return found


def resolve_one(key: str, display_name: str, smotrim_url: str) -> tuple[str, str, bytes | None]:
    w = fetch_tmdb_portrait(display_name, key)
    if w:
        return key, display_name, w
    w = fetch_wikipedia_portrait(display_name)
    if w:
        return key, display_name, w
    if smotrim_url:
        raw = fetch_url_bytes(smotrim_url, timeout=6.0)
        if raw:
            w = to_webp_96(raw)
            if w:
                return key, display_name, w
    return key, display_name, None


def main() -> None:
    OUT_ACTORS_DB.parent.mkdirs() if hasattr(OUT_ACTORS_DB.parent, "mkdirs") else OUT_ACTORS_DB.parent.mkdir(parents=True, exist_ok=True)
    OUT_ASSETS_DB.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(RUCINEMA_ACTORS_DB, OUT_ACTORS_DB)

    conn = sqlite3.connect(str(OUT_ACTORS_DB))
    cur = conn.cursor()
    existing = set(r[0] for r in cur.execute("SELECT actor_key FROM actor_map").fetchall())
    print(f"[actors.db] Base actors from RuCinema: {len(existing)}")

    candidates: dict[str, tuple[str, str]] = {}  # key -> (display, smotrim_url)

    for disp in CURATED_SMOTRIM_PERSONS:
        k = norm_key(disp)
        if k and k not in existing:
            candidates[k] = (disp, "")

    smotrim_map = fetch_smotrim_graphql_persons()
    print(f"[actors.db] Discovered {len(smotrim_map)} persons with photos on Smotrim brands")
    for k, (disp, surl) in smotrim_map.items():
        if k not in existing:
            candidates[k] = (disp, surl)

    if RUCINEMA_CATALOG_DB.is_file():
        cat = sqlite3.connect(f"file:{RUCINEMA_CATALOG_DB}?mode=ro", uri=True)
        counts: Counter[str] = Counter()
        disp_map: dict[str, str] = {}
        for director, cast_text in cat.execute(
            "SELECT director, cast_text FROM works WHERE countries LIKE '%СССР%' OR countries LIKE '%Росси%'"
        ):
            for blob in (director or "", cast_text or ""):
                for raw in re.split(r"[,;]", blob):
                    clean = raw.strip().split("/")[0].strip()
                    if 5 <= len(clean) <= 45 and not any(c.isdigit() for c in clean):
                        if any("а" <= ch.lower() <= "я" or ch in "ёЁ" for ch in clean):
                            k = norm_key(clean)
                            if len(k.split()) == 2 and k not in existing:
                                counts[k] += 1
                                disp_map.setdefault(k, clean)
        cat.close()
        for k, _ in counts.most_common(320):
            candidates.setdefault(k, (disp_map[k], ""))

    print(f"[actors.db] Fetching portraits for {len(candidates)} missing Soviet/Russian/Smotrim persons...")
    added = 0
    max_blob_id = cur.execute("SELECT COALESCE(MAX(blob_id), 0) FROM actor_blobs").fetchone()[0]

    with ThreadPoolExecutor(max_workers=24) as pool:
        futs = [pool.submit(resolve_one, k, disp, surl) for k, (disp, surl) in candidates.items()]
        for fut in as_completed(futs):
            k, disp, webp = fut.result()
            if not webp:
                continue
            sha = hashlib.sha256(webp).digest()
            row = cur.execute("SELECT blob_id FROM actor_blobs WHERE sha256=?", (sha,)).fetchone()
            if row:
                blob_id = row[0]
            else:
                max_blob_id += 1
                blob_id = max_blob_id
                cur.execute("INSERT INTO actor_blobs(blob_id, sha256, webp) VALUES (?, ?, ?)", (blob_id, sha, webp))
            cur.execute("INSERT OR REPLACE INTO actor_map(actor_key, display_name, blob_id) VALUES (?, ?, ?)", (k, disp, blob_id))
            added += 1

    total_actors = cur.execute("SELECT COUNT(*) FROM actor_map").fetchone()[0]
    unique_blobs = cur.execute("SELECT COUNT(*) FROM actor_blobs").fetchone()[0]
    now_iso = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    cur.execute("INSERT OR REPLACE INTO actors_meta(key, value) VALUES ('app', 'RuSmotrim')")
    cur.execute("INSERT OR REPLACE INTO actors_meta(key, value) VALUES ('built_at', ?)", (now_iso,))
    cur.execute("INSERT OR REPLACE INTO actors_meta(key, value) VALUES ('total_actors', ?)", (str(total_actors),))
    cur.execute("INSERT OR REPLACE INTO actors_meta(key, value) VALUES ('unique_blobs', ?)", (str(unique_blobs),))
    conn.commit()
    cur.execute("VACUUM")
    conn.close()

    shutil.copy2(OUT_ACTORS_DB, OUT_ASSETS_DB)
    mb = OUT_ACTORS_DB.stat().st_size / (1024 * 1024)
    print(f"[OK] Patched +{added} Soviet/Russian/Smotrim portraits! Total actors: {total_actors} ({mb:.2f} MB)")


if __name__ == "__main__":
    main()
