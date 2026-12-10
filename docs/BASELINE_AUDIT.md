# GetMediBD — Phase 0 Baseline Repository Audit

**Repository:** `https://github.com/Naim-006/GetMediBD` (`main` branch, local working tree unpushed)  
**Latest Verified Debug Build:** `.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon` -> `BUILD SUCCESSFUL` (`compileSdk 34`, `minSdk 24`, `targetSdk 34`, AGP `8.3.2`, Gradle `8.4`, Java 17 / Studio JBR 21).  
**Automated Test Coverage:** `0` unit tests (`app/src/test`) and `0` instrumented tests (`app/src/androidTest`). `testDebugUnitTest` reports `NO-SOURCE`.

---

## 1. Existing Stack & Dependencies (`app/build.gradle`)
- **Language & UI:** 100% Native Android **Java + XML** (`ViewBinding`, `Material 3`, `ConstraintLayout`, `RecyclerView`, `ViewPager2`, `SwipeRefreshLayout`). Note: `kotlin-android` plugin & `kotlin-stdlib` exist in Gradle for `androidx.*-ktx` & Supabase Kotlin library compatibility, but all application code is Java.
- **Visual Libraries Currently Included:** `BlurView 2.0.5`, `androidx.dynamicanimation`, `Lottie 6.3.0`, `Glide 4.16.0`.
- **Network / Backend Dependencies Declared:** `io.github.jan-tennert.supabase:supabase-kt:2.0.0`, `io.ktor:ktor-client-android:2.3.4`, `retrofit2:2.9.0`, `converter-gson:2.9.0`, `gson:2.10.1`.
  - **Audit Finding:** `supabase-kt` exposes Kotlin `suspend` APIs which cannot be cleanly consumed from pure Java without async coroutine bridges; Retrofit 2 + OkHttp against Supabase REST/Auth/Storage endpoints (or a thin repository adapter) fits Java cleanly.

---

## 2. Backend & Integration Status (Actual Codebase Inspection)
| Area | Existing Files | Actual Status | Impact / Notes |
| :--- | :--- | :--- | :--- |
| **Database / Supabase** | `db/remote/supabase/supabase.sql.txt`, `db/remote/api/ApiService.java`, `db/remote/storage/StorageService.java`, `db/local/LocalDatabase.java` | **STUBS / EMPTY** | `supabase.sql.txt` is 0 bytes; `ApiService`, `StorageService`, `LocalDatabase` contain only empty constructors / `onCreate`. All runtime data comes from in-memory `DemoEcosystemRepository` & `RiderRepository`. |
| **Authentication & Sessions** | `adb/auth/LoginActivity`, `RegisterActivity`, `OtpVerificationActivity`, `ForgotPasswordActivity`, `core/contracts/AuthContract` | **UI + LOCAL DEMO ONLY** | Local form validation works (`Validator.java`). No real OTP SMS, JWT token persistence, or server-authoritative role check. `PortalSelectorActivity` currently lets any user jump into any of the 5 portals. |
| **Maps & GPS** | `adb/map/location/LocationService`, `adb/map/pharmacy/PharmacyMapService`, `portals/rider/tracking/RiderLocationService` | **PARTIAL (RIDER) / STUB (MAP)** | `LocationService` & `PharmacyMapService` are empty constructors. `RiderLocationService` implements a foreground notification + Google Maps `Intent.ACTION_VIEW` deep-link helper (`openGoogleMapsNavigation`), without live GPS streaming to backend or Android 14 `foregroundServiceType="location"` manifest attribute. |
| **OCR & AI Matching** | `adb/ai/prescription/PrescriptionOCR`, `PrescriptionProcessor`, `adb/ai/matcher/MedicineMatcher`, `adb/ai/ocr/tesseract/TesseractOCRService` | **STUBS** | Return `null` / `false` / `0.0`. Package headers declare `com.getmedbd.ai.*` / `com.getmedbd.ocr.*`. `PrescriptionFragment` uses a delayed `Handler` UI simulation. |
| **Payments** | `adb/payment/gateway/PaymentGateway`, `CheckoutManager`, `TransactionManager` | **STUBS** | Empty constructors; `CheckoutActivity` simulates `bKash`, `Nagad`, `Card`, `COD` locally. |
| **Notifications & Realtime** | `adb/notification/fcm/FCMService`, `RealtimeService`, `NotificationsActivity` | **STUBS + IN-MEMORY LIST** | `FCMService` & `RealtimeService` are empty classes; notifications update in-memory only via `DemoEcosystemRepository.EcosystemListener`. |
| **Rider Portal** | `portals/rider/*` (Jhuma PR #37 + onboarding/return enhancements) | **WORKING LOCAL LIFECYCLE** | `RiderRepository` manages active delivery, pickup OTP (`verifyPickup`), transit (`startTransit`), POD (`ProofOfDeliveryActivity`), earnings, COD remittance, and completed history synced with `DemoEcosystemRepository`. |
| **Customer, Pharmacy, Admin, SuperAdmin** | `portals/customer/*`, `portals/pharmacy/*`, `portals/admin/*`, `portals/superintendent/*` | **COMPLETE DEMO UI + LOCAL STATE** | All primary & secondary screens, form validation, filters, search, multi-vendor cart math, Rx flow, KYC queue, RBAC toggles, and audit stream run on in-memory `DemoEcosystemRepository`. |

---

## 3. Critical Architectural & Security Gaps Identified
1. **No Portal Role Isolation / Guards:** `PortalSelectorActivity` and header `"Portals ▾"` buttons let any user open `Pharmacy`, `Rider`, `Admin`, or `SuperAdmin` screens directly with zero authentication or role checks.
2. **Entry Flow Mismatch vs Target Product Spec:** Current launch routes `SplashActivity -> WelcomeActivity` (4-slide carousel + Guest/Portals) `-> LoginActivity`. Target spec requires a dedicated clean **Welcome / Role Selection Screen** with **4 visible options** (`Customer Login/Sign Up`, `Explore as Guest`, `Pharmacy Login`, `Rider Login`) and a **5-tap hidden trigger** revealing `Admin Login` & `Super Admin Login`.
3. **Theme Default & Visual Restraint Mismatch:** `ThemeManager` currently defaults to Dark mode (`KEY_DARK_MODE = true`) with heavy glassmorphism (`BlurView`, `AmbientBokehView`, radial gradient dark canvas, floating shadows). Target design system requires a **clean Light-themed interface as the default** (emerald green, white, soft neutral, light sage, minimal glassmorphism/gradients/decorative effects).
4. **Package Organization & Service Naming:** `adb/ai/*`, `adb/auth/*`, `adb/map/*`, `adb/notification/*`, `adb/payment/*` sit under `adb/` with mixed package declarations, while business logic for orders/cart/admin/superadmin sits combined in `DemoEcosystemRepository` rather than separated repositories/use-cases per domain.
5. **Release Hardening Missing:** `app/build.gradle` sets `release { minifyEnabled false }` with no signing config, no `BuildConfig` environment fields, and `AppConstants.BASE_URL` points to an unverified placeholder `"https://api.getmedbd.com"`.
