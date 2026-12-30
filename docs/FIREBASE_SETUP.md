# Firebase Setup Guide for Dropora

Dropora builds and runs cleanly in **Local Mode** out of the box without any Firebase credentials.
Follow the steps below to enable live **Firebase Auth**, **Cloud Firestore** real-time sync, and **Firebase Analytics**.

## 1. Create a Firebase Project
1. Open [Firebase Console](https://console.firebase.google.com/) and create a new project.
2. Register an **Android app** with package name `com.dropora.app`.
3. Download `google-services.json` and place it at:
   ```text
   app/google-services.json
   ```
   *(This file is git-ignored; see `app/google-services.json.template` for the expected JSON structure.)*

## 2. Enable Firebase Services
- **Authentication**: Enable **Email/Password** and **Anonymous** sign-in providers.
- **Cloud Firestore**: Create a database in production mode (or test mode during development).
- **Analytics**: Automatically enabled once `google-services.json` is added.

## 3. Deploy Firestore Security Rules
```powershell
firebase deploy --only firestore:rules
```

## 4. Collections Synced
| Collection | Feature Domain |
|---|---|
| `users/{uid}` | Profile, role, preferences |
| `users/{uid}/emergency_contacts/{id}` | Personal emergency contacts |
| `drops/{id}` | Parcel drops & tracking timeline |
| `hubs/{id}` | Smart locker hub availability |
| `relief_requests/{id}` | Community relief requests |
| `relief_resources/{id}` | Inventory stock & thresholds |
| `volunteers/{id}` | Volunteer roster & verification |
| `allocations/{id}` | Material allocations |
| `route_stops/{id}` | Multi-stop route planner (`orderIndex` preserved) |
| `reports_logs/{id}` | Report export audit trail |

## 5. Rebuild & Verify
Run:
```powershell
.\gradlew.bat exportDroporaApk
```
The **Firebase Cloud Sync** card in **Profile** and **Admin Dashboard** will automatically switch from `Local Mode` to `Cloud Synced` once signed in.
