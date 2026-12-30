# RuSmotrim — Правила проекта

Родительский контекст: `C:\_CODE\AGENTS.md`  
Смежный проект (независимый, не модифицировать без явного запроса): `C:\_CODE\Android\RuCinema`

## 1. Общие правила
- Всегда отвечать пользователю **на русском языке**.
- Следовать принципу **CONTINUE, DON'T RESTART**: перед началом работы читать `PROJECT_STATUS.md`.
- Целевые платформы:
  1. **Android-смартфоны и планшеты** (`:app`, `applicationId = "com.rusmotrim.app"`, `minSdk = 26`).
  2. **Android TV приставки / Dune HD** (`LEANBACK_LAUNCHER`, интерфейс Lampa ТВ с D-Pad фокусом `tvFocusHighlight`, поддержкой цветных кнопок `🔴 🟢 🟡 🔵` / `F9–F12` и ViMu Media Player).
  3. **Windows 11 x64** (`:desktop`, Compose Multiplatform Desktop + интеграция с `PotPlayer`, `VLC`, `MPC-BE/HC`, `mpv`, системным треем и DWM).

## 2. Специфика API «Смотрим»
- Публичный GraphQL эндпоинт: `https://apis.smotrim.ru/graphql?page=<op>&body=<md5(query)>&vars=<md5(variablesJson)>`.
- **Критическое правило CDN**: никогда не добавлять `nocache=1` к URL GraphQL-запросов (вызывает HTTP 403 на стороне nginx).
- Прямые потоки эфиров и VOD: `https://player-api.smotrim.ru/api/v1/{channel|video|audio}/{id}` с заголовками `Origin: https://smotrim.ru` и `Referer: https://smotrim.ru/`.
- При сохранении аудио на локальный носитель всегда соблюдать флаг `downloadAvailability.status` из ответа API.

## 3. Версионирование и сборка
- При любых изменениях поднимать `versionCode` (`+1`) и `versionName` (`+0.01`) в `app/build.gradle.kts`, синхронизировать `PROJECT_STATUS.md`.
- Сборка Android APK: `powershell -ExecutionPolicy Bypass -File scripts\build_release.ps1` (`releases\RuSmotrim-v<ver>.apk`).
- Сборка Windows 11: `powershell -ExecutionPolicy Bypass -File scripts\build_windows_release.ps1` (`releases\windows\RuSmotrim\RuSmotrim.exe` и `Portable.zip`).
