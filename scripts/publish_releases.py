from __future__ import annotations

import argparse
import json
import re
import subprocess
from datetime import datetime, timezone
from pathlib import Path

from huggingface_hub import CommitOperationAdd, HfApi

DEFAULT_HF_REPO = "SaidAuitaKlg/RuSmotrim-Releases"
ROOT_DIR = Path(__file__).resolve().parent.parent


def detect_version() -> tuple[str, int]:
    gradle_text = (ROOT_DIR / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    ver_m = re.search(r'versionName\s*=\s*"([^"]+)"', gradle_text)
    code_m = re.search(r'versionCode\s*=\s*(\d+)', gradle_text)
    ver = ver_m.group(1) if ver_m else "1.07"
    code = int(code_m.group(1)) if code_m else 107
    return ver, code


def publish_huggingface(ver: str, code: int, notes: str, repo_id: str) -> None:
    api = HfApi()
    api.create_repo(repo_id=repo_id, repo_type="dataset", private=False, exist_ok=True)

    rel_dir = ROOT_DIR / "releases"
    apk_file = rel_dir / f"RuSmotrim-v{ver}.apk"
    win_zip = rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11-Portable.zip"
    win_exe = rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11-Setup.exe"
    win_msi = rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11.msi"
    actors_db = rel_dir / "actors.db"

    if not apk_file.is_file():
        raise FileNotFoundError(f"APK not found: {apk_file}")

    base_url = f"https://huggingface.co/datasets/{repo_id}/resolve/main"
    manifest = {
        "schema": 1,
        "tag_name": f"v{ver}",
        "version_name": ver,
        "version_code": code,
        "updated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "release_notes": notes,
        "apk_name": apk_file.name,
        "size_bytes": apk_file.stat().st_size,
        "download_url": f"{base_url}/app/{apk_file.name}",
    }
    if win_zip.is_file():
        manifest["win_portable_name"] = win_zip.name
        manifest["win_portable_size_bytes"] = win_zip.stat().st_size
        manifest["win_portable_url"] = f"{base_url}/app/{win_zip.name}"

    manifest_path = rel_dir / "app_manifest.json"
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")

    ops = [
        CommitOperationAdd(path_in_repo="app/app_manifest.json", path_or_fileobj=str(manifest_path)),
        CommitOperationAdd(path_in_repo=f"app/{apk_file.name}", path_or_fileobj=str(apk_file)),
    ]
    if win_zip.is_file():
        ops.append(CommitOperationAdd(path_in_repo=f"app/{win_zip.name}", path_or_fileobj=str(win_zip)))
    if win_exe.is_file():
        ops.append(CommitOperationAdd(path_in_repo=f"app/{win_exe.name}", path_or_fileobj=str(win_exe)))
    if win_msi.is_file():
        ops.append(CommitOperationAdd(path_in_repo=f"app/{win_msi.name}", path_or_fileobj=str(win_msi)))
    if actors_db.is_file():
        ops.append(CommitOperationAdd(path_in_repo="actors/actors.db", path_or_fileobj=str(actors_db)))

    print(f"[HF] Uploading {len(ops)} release files to https://huggingface.co/datasets/{repo_id} ...")
    api.create_commit(
        repo_id=repo_id,
        repo_type="dataset",
        operations=ops,
        commit_message=f"Publish RuSmotrim v{ver} release & actors.db",
    )
    print(f"[HF OK] Published v{ver} to Hugging Face: {base_url}/app/app_manifest.json")


def publish_github(ver: str, notes: str) -> None:
    rel_dir = ROOT_DIR / "releases"
    tag = f"v{ver}"
    assets = [
        rel_dir / f"RuSmotrim-v{ver}.apk",
        rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11-Portable.zip",
        rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11-Setup.exe",
        rel_dir / "windows" / f"RuSmotrim-v{ver}-Win11.msi",
    ]
    existing_assets = [str(p) for p in assets if p.is_file()]
    check = subprocess.run(["gh", "release", "view", tag], cwd=str(ROOT_DIR), capture_output=True, text=True)
    if check.returncode != 0:
        subprocess.run(
            ["gh", "release", "create", tag, "--title", f"RuSmotrim {tag}", "--notes", notes],
            cwd=str(ROOT_DIR),
            check=True,
        )
    for asset_path in existing_assets:
        subprocess.run(["gh", "release", "upload", tag, asset_path, "--clobber"], cwd=str(ROOT_DIR), check=True)
    print(f"[GitHub OK] Published {tag} to GitHub Releases!")


def main() -> None:
    parser = argparse.ArgumentParser(description="Publish RuSmotrim release to GitHub & Hugging Face")
    parser.add_argument("--hf-repo", default=DEFAULT_HF_REPO)
    parser.add_argument("--notes", default="RuSmotrim release update")
    parser.add_argument("--skip-github", action="store_true")
    parser.add_argument("--skip-hf", action="store_true")
    args = parser.parse_args()

    ver, code = detect_version()
    if not args.skip_hf:
        publish_huggingface(ver, code, args.notes, args.hf_repo)
    if not args.skip_github:
        publish_github(ver, args.notes)


if __name__ == "__main__":
    main()
