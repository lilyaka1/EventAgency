# Event Agency Android

Native Android client written in Java for the Event Agency Spring REST backend in this repository.

## Run

1. Start the backend and PostgreSQL from the repository root (`docker compose up --build`).
2. Open `android-client` in Android Studio and let Gradle sync.
3. Run the `app` configuration in an emulator. Debug points at `http://10.0.2.2:8080/api/`.
4. For a physical device, use `adb reverse tcp:8080 tcp:8080`; set `STUDENTHUB_DEBUG_API_URL=http://127.0.0.1:8080/api/` in Gradle properties.

Release is HTTPS-only and uses the placeholder `https://example.invalid/api/`; set a real deployment URL with the `STUDENTHUB_API_URL` Gradle property before creating a release build.

The app has login/session restoration, role-aware navigation, event search and paging, event CRUD/archive/restore, notes, bulk archive, CSV preview/import, analytics, event type references, admin user creation, role and activation management, password reset and audit views, editable/pinnable notes, and password change. The backend currently exposes CSV export as a download endpoint; the app's export action is designed to save that response using Android's document picker.
