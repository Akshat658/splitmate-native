# SplitMate native Android — 3.1 release candidate

Separate Kotlin + Jetpack Compose application, Material 3, no WebView. Native screens for circles, people, activity, account, expense editor/payer/split, group settings and totals. Existing v3 FastAPI and Supabase services are unchanged. Original forest/lime design, not a copy of Splitwise.

## Build without Android Studio
1. Create a **new private GitHub repository** (e.g. splitmate-native) and upload the contents of this folder, including the hidden .github/workflows/native-android.yml file. Do not replace the live splitmate-v3 repo.
2. Open Actions > Native Android APK > Run workflow, branch main. Enter the v3 Supabase **publishable** key only. The API and Supabase project URL are already configured to the v3 test services. Never enter a service-role key, database password, or access token.
3. The workflow runs the Kotlin unit tests and compiles a debug APK. Download the SplitMate-native-APK artifact from the successful run, extract app-debug.apk, and install on your Android device.
4. Use the existing approved v3 test accounts. The test PWA and Android client share data. No changes to CORS, Render, Vercel, Supabase, or schema are needed for this native client.
5. This is a debug-signed testing build, not a production-signed APK. For permanent distribution, create a persistent release signing key and configure secure CI signing; never commit the private key. Debug signers may change between runner builds.

## Scope and limitations
- Native Material controls, system/light/dark themes, transition animations, circular expense reveal, haptics, date picker, system image picker, camera thumbnail, receipts (650 KB maximum), direct circles, group membership, comments, partial/full payments, share calculations, CSV/JSON backup.
- Encrypted session storage via Android Keystore, token refresh and authenticated API calls; errors surfaced in UI; periodic refresh while foreground app is active. No WebView or local plaintext ledger cache.
- Circle sharing sends name and ID, not a validated deep link. No public enrollment, push notifications, offline editing, premium receipt OCR, currency conversion or payment processing.
- No dedicated Room database, Retrofit or Coil: this implementation uses native HttpURLConnection/coroutines, org.json, Compose state and platform image decoding. Avoids extra dependencies. Split mode picker uses horizontally scrollable chips, not swipeable pager.
- SDK, Gradle and Kotlin compiler unavailable in this workspace. Source reviewed and tests supplied, but APK compilation and device visual/functional tests have not been performed. GitHub Actions is the first build gate. No claim of final production readiness.
