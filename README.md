# KC Smart Prefect Board (KCSPB)

**School:** G/P.DE S. Kularathna College – Ambalangoda, Sri Lanka  
**Languages:** Bilingual — සිංහල (Sinhala) & English  
**Platform:** Native Android App (Kotlin + Jetpack Compose + Material 3) with shared Firebase Authentication & Cloud Firestore backend for cross-platform Web Portal login.

## Implemented Features

1. **Emerald Green & Antique Gold Branded Material 3 UI**
   - Custom adaptive launcher icon (`#06513C` background + Antique Gold shield mark)
   - Local bundled Google Fonts: **Playfair Display**, **Plus Jakarta Sans**, **Noto Sans Sinhala**, **JetBrains Mono**
   - Live English ↔ Sinhala language toggle persisted via DataStore & synced to Firestore profile

2. **5 Separate Role-Based Login Portals**
   - **Admin Portal** (`පරිපාලන පිවිසුම`) — explicit admin authorization required (`admins` registry + verified bootstrap owner email)
   - **Prefect Board Portal** (`ශිෂ්‍ය නායක පිවිසුම`) — Head, Deputy, Senior, Junior, and Assistant Prefects (Head Prefect does NOT auto-become Admin)
   - **Teacher Portal** (`ගුරු පිවිසුම`)
   - **Student Portal** (`ශිෂ්‍ය පිවිසුම`)
   - **Parent Portal** (`දෙමාපිය පිවිසුම`)
   - Uses Jetpack **Credential Manager + Google Sign-In (`GetSignInWithGoogleOption`)** exclusively.

3. **Real Android NFC & Secure Opaque QR System**
   - Live `NfcAdapter` foreground dispatch (reads NDEF URI/Text tokens & hardware UID hex)
   - NDEF card **Writer Mode** to encode non-PII `kcspb://id/<token>` tokens onto writable NFC cards
   - Pure-Kotlin deterministic QR badge generator (no personal PII embedded in badges)
   - Camera permission flow for QR workflows + manual Admission Number / Token lookup

4. **Offline-First Sync Queue (Room + Firestore)**
   - Offline NFC/QR attendance scans are persisted safely to Room (`pending_sync_ops`)
   - Deterministic anti-duplicate IDs (`${dateKey}_${targetId}_${mode}`) prevent duplicate check-ins
   - Live Online/Offline status chip & one-tap **Sync Now** recovery

5. **Full Management Modules**
   - Live Dashboard (real Firestore-calculated metrics only — zero invented statistics)
   - Prefect Directory (5 Sinhala default positions + custom positions + QR/NFC badges)
   - Student Directory (duplicate admission number guard + CSV Export)
   - Attendance Register & Duty Management
   - Merit & Demerit Proposals (human Admin approval required)
   - Meetings, Events & Academic Calendar (Holidays separated)
   - Leave Requests & Strictly Confidential Welfare Complaints
   - Equipment Inventory (with QR/NFC tracking)
   - Bilingual Announcements (with user-initiated manual WhatsApp / Share Intent)
   - Admin Approval Centre (including AI-proposed actions)
   - Official PDF Certificate Draft Generator (blank physical signature lines — never fabricates official seals/signatures)
   - Immutable Append-Only Audit Logs & JSON/CSV Backup Exports

6. **KC Smart AI (Firebase AI Logic)**
   - Streaming bilingual AI assistant powered by `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`)
   - Protected by Firebase App Check (`configureAppCheck(this, intent)`) — **no API key required**
   - Voice Input (`RecognizerIntent`) & Text-to-Speech (`TextToSpeech`)
   - Source category badges: `[VERIFIED]` School KB / `[GENERAL]` AI Knowledge / `[UNVERIFIED]` Needs Verification
   - Strictly **ADVISORY ONLY** — offers one-tap **Send to Approval Centre** for human Admin review

## Web Portal Login Companion

Both this Android app and any Web Portal frontend share the exact same Firebase backend:
- **Firebase Project ID:** `planning-with-ai-d7698`
- **Firestore Database ID:** `ai-studio-android-kcspbpre-315e2ffd-0627-4993-a5ee-488d32939095`
- **Auth Provider:** Google Sign-In

## Security Rules & Testing

- Security rules: `firestore.rules` (default-deny, verified-email admin check, anti-escalation, PII isolation, server timestamp bounds, immutable audit logs)
- Schema blueprint: `firebase-blueprint.json`
- Emulator rules tests: `firestore.test.js` (`firebase emulators:start --only firestore` on port `8085`)
- Backup & Recovery: Use the **Web & Backup** screen to export JSON backups & Student CSVs manually (Firebase Spark free-tier friendly).

## Free-Tier Notes & Known Limitations

- Cloud Firestore & Firebase AI Logic run within Firebase free-tier daily quotas.
- If a device lacks NFC hardware or NFC is disabled, QR badge lookup & Admission Number entry remain fully operational.
- Firebase Storage (file/photo uploads) and FCM push notifications require separate manual setup in the Firebase Console if needed later.
