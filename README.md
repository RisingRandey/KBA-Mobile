# KBA Mobile 1.0.0

Native Android client prototype upgraded into the first connected CCTV build. Kotlin + Jetpack Compose.

## Included

- Corporate login via `POST /api/check_auth/`.
- Encrypted local storage for the returned account identity (`user_id`, `user_group`). Password is not stored.
- Authenticated API requests with the same JSON-shaped `Authorization` header observed in the supplied browser traffic.
- Store directory with pagination (`page`, `size`), local search across loaded results and territory chips.
- Store detail with latest screenshot per camera, camera grid and enlarged image dialog.
- Automatic screenshot refresh: 10 / 20 / 30 / 60 seconds.
- Settings, refresh toggle and logout.
- Screenshot requests include the account Authorization header; image disk and memory caches are disabled.

## API endpoints used

Base API: `https://kba.krasnoe-beloe.ru:1082/api/`

- `POST check_auth/` with JSON `{ "login": "...", "password": "..." }`
- `GET video_analytics_cctv_paginatios/?page=1&size=30`
- `GET analytics/cctv_screenshots_latest/{storeNumber}/`

Screenshot path prefix: `https://kba.krasnoe-beloe.ru:1083`.

The app intentionally does not implement other write operations or camera-control actions. It uses only the signed-in user's own identity returned by the login endpoint. The server-side Authorization scheme observed in the HAR is not a cryptographically strong user credential; this should be reviewed by corporate IT/security before wider deployment.

## Build

Open in Android Studio or use Codemagic with `codemagic.yaml`. Java and Kotlin targets are both JVM 17. Debug APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## Network notes

The API and image hosts use non-standard ports. Access may require the corporate network or VPN. The live image endpoint on port 3001 is deliberately not enabled in this build because its URL and access requirements have not been verified. This version refreshes the latest JPEG screenshots instead.

## Important security note

The original HAR shared during development contained a login password and session-related data. Revoke the exposed session and change that password if this has not already been done. Do not commit credentials, session IDs, or employee personal data to source control.
