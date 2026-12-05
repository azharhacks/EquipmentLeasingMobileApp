# Backend API

This is a Kotlin/Ktor REST API backed by an embedded SQLite database at `backend/data/equipment-leasing.db`. Equipment listings, rental requests, and rental statuses persist when the backend restarts. On first startup, existing equipment in `backend/data/equipment.json` is imported if the database has no equipment yet. Keep the JSON file as a migration copy; SQLite is the live source after migration.

## Run locally

1. In Android Studio, sync the Gradle project after dependency changes.
2. In Android Studio, open **View > Tool Windows > Terminal**. From the project root, run `./gradlew :backend:run` (Windows PowerShell: `.\gradlew.bat :backend:run`). Keep this terminal session running while you use the app.
3. Launch the Android app on the emulator. It connects to `http://10.0.2.2:8082`, the Android emulator's route to the computer running the backend. No `adb reverse` command is needed.
4. For a physical phone, use a deployed API URL or change `API_BASE_URL` in `frontend/android/src/main/java/com/example/equipmentleasing/common/api/KtorEquipmentApi.kt` to the computer's LAN IP and make sure both devices can reach each other.

The server listens on port `8082` by default; open `http://localhost:8082/api/health` on the computer to confirm it is responding. Set the `PORT` environment variable to use another port. A local backend stops when its run session or computer stops; deploy the API and use a hosted database for continuous access without starting it manually.
The manager can add a listing with a description and photo from the Equipment tab. Listing fields and the compressed photo are stored in SQLite and returned by `GET /api/equipment`, which the renter catalog refreshes every 15 seconds while open. Rental requests are also stored; managers approve a request, mark it rented, and confirm return. Approving/activating a rental marks the equipment unavailable; confirming return marks it available again.

## Routes

- `GET /api/equipment?category=&location=`
- `POST /api/manager/equipment`
- `POST /api/rental-requests`
- `GET /api/rentals/me`
- `GET /api/manager/requests`
- `PATCH /api/manager/requests/{id}`
- `GET /api/admin/users`

Manager/admin routes use a preview role header in this prototype. Replace it with real authentication and server-issued roles before handling real accounts.
