# Equipment Leasing

Android client and backend are kept in separate top-level folders:

```text
frontend/android/       Android Studio app (Kotlin + Jetpack Compose)
  .../common/           Shared theme, UI components, API contracts
  .../users/renter/     Renter screens
  .../users/equipmentmanager/ Manager screens
  .../users/admin/      System administrator screens
backend/                Independent backend API project boundary
```

The Android app and Ktor backend are connected for equipment browsing and creation, rental requests, manager approvals and returns, and admin user listing. The backend uses SQLite at `backend/data/equipment-leasing.db` so equipment and rental state persist across restarts. Start `:backend:run` before launching the app in an emulator. Use the role preview control to switch experiences; it sends demo role headers and is not authentication. See `backend/README.md` for run instructions and API details.
