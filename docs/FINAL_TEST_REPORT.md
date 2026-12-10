# GetMediBD — Final Build & QA Verification Report

**Build Command:** `.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon` (JDK 21 / Android Studio JBR, `compileSdk 34`, `minSdk 24`)  
**Status:** Updated upon final verification run below.

---

## 1. Automated Unit Test Coverage (`app/src/test/java/com/getmedbd/`)
| Test Class | QA Matrix Scenarios Covered | Mode |
| :--- | :--- | :--- |
| `AuthAndIsolationTest` | Customer-only portal boundary; Guest allowed public routes & denied protected/partner/admin routes; Pharmacy vs Rider isolation; Suspended / Pending KYC / Expired session rejection; Admin vs SuperAdmin granular permission boundaries | Automated JUnit 4 |
| `DemoLifecycleAndValidationTest` | Bangladesh phone/email/password validation; `৳` BDT formatting; Guest-to-Customer cart state preservation & explicit logout state clearing; Customer Checkout + `MEDI10` coupon -> Pharmacy `Ready for Rider` -> `RiderRepository` handoff | Automated JUnit 4 |

---

## 2. Role & Security Matrix Verification Summary
| Scenario | Implementation Verification | Tested Method |
| :--- | :--- | :--- |
| Customer login -> Customer Home | `AuthSessionManager.authenticate(..., CUSTOMER)` -> `NavigationCoordinator.routeForSession` | `AuthAndIsolationTest` + Manual UI inspection target |
| Guest entry -> Public marketplace | `AuthSessionManager.startGuestSession()` -> `MainActivity` (`allowGuestAccess = true`); Checkout/Orders/Rx gated | `AuthAndIsolationTest` + Code verified |
| Hidden 5-tap Admin & SuperAdmin reveal | `WelcomeActivity.handleHiddenAdminGesture()` requires 5 taps on `ivWelcomeBrandLogo` within 2.2s window | `WelcomeActivity` |
| Unauthorized cross-portal route / deep link | `BaseActivity.onCreate()` runs `NavigationCoordinator.enforceAccessOrRedirect` before layout inflation | `AuthAndIsolationTest` + `BaseActivity` |
| Pharmacy ownership scoping | `PharmacyOverviewFragment`, `PharmacyOrdersFragment`, `PharmacyPrescriptionsFragment`, `EarningsFragment`, `PharmacyOrderDetailActivity` scope strictly by `CurrentSession.getScopedEntityId()` | Code verified |
| Logout private state clear | `AuthSessionManager.signOut(false)` wipes saved session prefs & calls `DemoEcosystemRepository.clearPrivateSessionState(false)` | `DemoLifecycleAndValidationTest` |

---

## 3. Remaining External Production Wiring Notes
- Remote Supabase schema (`supabase.sql.txt`), live SMS OTP delivery, payment webhook verification (`bKash`/`Nagad`/`SSLCommerz`), FCM server triggers, live GPS telemetry, and production R8/keystore signing remain external server/environment setup tasks outside the local Android APK build.
