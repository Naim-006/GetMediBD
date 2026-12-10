# GetMediBD — Phase 0 Codebase Audit & Simulation-to-Production Migration Plan

**Audit Date:** 2026-12-09  
**Stack:** Native Android (Java 17 + XML + ViewBinding + Material Components + Retrofit 2.9.0 + Gson 2.10.1 + Glide 4.16.0)  
**Target SDK:** minSdk 24 · compileSdk 34 · targetSdk 34  
**Backend:** Supabase (`https://dvmlzgwkwbrndvtslwtb.supabase.co` via `local.properties` `BuildConfig` fields)

---

## 1. Phase 0 Audit Findings — Existing Implementations vs. Simulations

| Component / Class | Current State Observed | Classification | Migration Target |
| :--- | :--- | :--- | :--- |
| `core/auth/*` (`AuthSessionManager`, `SupabaseAuthHelper`, `EncryptedSessionStore`, `SupabaseAccessService`, `NavigationCoordinator`) | Real GoTrue sign-in/signup/OTP phone link/MFA challenge/refresh token API + Keystore AES-256-GCM session store + RBAC RPC (`get_my_access_context`). | **Partially Real (Auth)** | Harden proactive token refresh on `isExpired()`, enforce MFA gating for Admin/SuperAdmin when `aal != aal2`, ensure Pharmacy/Rider registration transitions directly into real KYC document upload & server-authoritative `pending` role state. |
| `db/demo/DemoEcosystemRepository.java` | Singleton holding hardcoded seed data (`pharmacies`, `medicines`, `orders`, `prescriptions`, `addresses`, `disputes`, `riders`, `auditLogs`, `platformSettings`) + fire-and-forget `SupabaseLiveSync` hooks. Mutates local lists optimistically regardless of server outcome. | **Hybrid Simulation + Fire-and-Forget Sync** | Isolate behind `AppEnvironmentConfig.isDemoMode()` strictly for explicit dev/offline testing; production flows must invoke `core/contracts/*` implementations backed by Supabase with honest loading/success/failure callbacks (`ServiceResult<T>`). |
| `portals/rider/data/RiderRepository.java` | Hardcodes `RIDER-713 ("Jhuma")`, 2 available & 3 completed sample deliveries, and a `"1234"` OTP bypass in `verifyPickup()` / `completeDelivery()`. | **In-Memory Simulation** | Route through `DeliveryContract` / `SupabaseDeliveryRepository` calling atomic Postgres RPC (`claim_delivery_atomic`), server OTP check (removing `"1234"` bypass in production mode), and `delivery_proofs` bucket upload. |
| `db/local/LocalDatabase.java` | Empty `SQLiteOpenHelper` (`onCreate`/`onUpgrade` blank). | **Empty Placeholder** | Retain minimal safe offline cache tables (`cached_catalog`, `pending_sync_meta`) or document deprecation in favor of live PostgREST + EncryptedSessionStore. |
| `portals/customer/checkout/CheckoutActivity.java` | Shows `btnSimulatePending` & `btnSimulateFailure`, labels payment methods `"Simulated Checkout UI"`, generates random client OTP, and calls `placeDemoOrder()` unconditionally. | **Simulated UI** | Hide simulation test buttons in production mode; wire `btnCheckoutConfirmOrder` to `OrderContract.checkoutCartMultiVendor(...)` + server-created `PaymentContract` session (`bKash` / `Nagad` / `SSLCommerz` / `COD`), showing real loading & server error states without faking success. |
| `portals/customer/prescription/PrescriptionFragment.java` | Camera/gallery buttons immediately flip to static step 1 preview; `startSimulatedScan()` waits 1200ms and injects hardcoded `DetectedLine`s (`m3`, `m5`, `m1`). | **Simulated OCR & Upload** | Integrate real Android camera/gallery pickers (`ActivityResultContracts.TakePicture` & `GetContent`), compress & upload privately via `StorageContract` (`customer-prescriptions` bucket), and insert real `prescriptions` + `prescription_items` + optional backend OCR webhook candidate extraction (explicitly marked for pharmacist review). |
| `portals/pharmacy/onboarding/PharmacyOnboardingActivity.java` | Pre-fills `"Shohag Medico"`, fakes `dgdaUploaded` / `tradeUploaded` / `pcbUploaded` booleans, mutates `DemoEcosystemRepository.pendingPharmacies` directly without file storage or user linkage. | **Simulated Onboarding** | Attach real document picker + upload to private `pharmacy-documents` bucket, write `pharmacies` + `verification_documents` + `approval_requests` rows for authenticated applicant user ID. |
| `portals/rider/onboarding/RiderOnboardingActivity.java` | Pre-fills `"Tanvir Hasan"`, fakes NID/license upload booleans, adds local `RiderApplicant` only. | **Simulated Onboarding** | Attach real document upload to private `rider-documents` bucket, persist `riders` + `verification_documents` + `approval_requests` scoped to `auth.uid()`. |
| `portals/rider/verification/ProofOfDeliveryActivity.java` | `btnTakePhoto` sets `isPhotoCaptured = true` with a static drawable and passes `"mock_photo_uri"`; reveals customer `deliveryOtp` in EditText hint! | **Simulated POD + Security Leak** | Remove OTP hint leak; launch real camera capture, upload proof image to `delivery-proofs` bucket, and verify OTP + complete delivery via atomic RPC `complete_delivery_atomic`. |
| `portals/rider/tracking/RiderLocationService.java` | Reads static latitude/longitude once from `RiderRepository` and fires static callback. | **Stub Location Service** | Subscribe to `LocationManager` / GPS & network location updates with runtime permission checks and batch-upsert `rider_locations` table cleanly while active delivery is running. |
| `core/contracts/*` | Existing interfaces (`CatalogContract`, `OrderContract`, `PrescriptionContract`, `DeliveryContract`, `GovernanceContract`) lack `ServiceResult`, loading/auth-expired callbacks, Storage/Payment contracts, and have zero production implementations. | **Partial Contracts** | Expand contracts + add `StorageContract`, `PaymentContract`, `ServiceResult<T>`, and real `db/remote/repository/Supabase*Repository` implementations selected via `RepositoryProvider`. |
| `app/src/main/java/com/getmedbd/db/remote/supabase/supabase.sql.txt` | Monolithic single SQL file covering identity + 10 tables. Missing normalized `cart_items`, `order_items`, `order_status_history`, `pharmacy_inventory`, `inventory_transactions`, `payments`, `payment_transactions`, `refunds`, `commissions`, `payout_ledger`, `pharmacy_payouts`, `rider_earnings`, `verification_documents`, `approval_requests`, `rider_locations`, `delivery_proofs`, `notifications`, storage buckets, and atomic transaction RPCs. | **Baseline Schema Only** | Split into versioned production SQL migrations under `supabase/migrations/0001..0006` + Storage bucket RLS + atomic RPC functions. |

---

## 2. Prioritized Migration Checklist (Dependency Order)

1. **Phase 1 — Authentication & Onboarding Hardening:**
   - Proactive token refresh when `session.isExpired()` and refresh token is available.
   - Phone login fallback via Edge Function / PostgREST verified-alias RPC boundary (never querying `profiles` anonymously) + clearer UX when native phone sign-in requires linking in `SecuritySettingsActivity`.
   - Admin/SuperAdmin strict MFA gate (`aal2` required when enrolled; clear enrollment guidance if `aal1`).
   - Connect `PharmacyOnboardingActivity` & `RiderOnboardingActivity` to authenticated KYC state (`PENDING_APPROVAL` / `ACTION_REQUIRED` / `REJECTED`).
2. **Phase 2 — Versioned PostgreSQL Schema (`supabase/migrations/`):**
   - `0001_identity_and_governance.sql` (`profiles`, `user_roles`, `account_status`, `admin_permissions`, `pharmacies`, `pharmacy_branches`, `riders`, `verification_documents`, `approval_requests`, `auth_audit_events`)
   - `0002_catalog_and_inventory.sql` (`medicine_categories`, `medicines`, `medicine_images`, `pharmacy_inventory`, `inventory_transactions`, `customer_addresses`, `customer_preferences`, `favorites`)
   - `0003_carts_orders_and_prescriptions.sql` (`carts`, `cart_items`, `orders`, `order_items`, `order_status_history`, `pharmacy_order_assignments`, `prescriptions`, `prescription_items`, `prescription_quotes`, `prescription_attachments`, atomic `checkout_cart_multi_vendor` RPC)
   - `0004_delivery_and_finance.sql` (`deliveries`, `rider_assignments`, `rider_locations`, `delivery_status_history`, `delivery_proofs`, `payments`, `payment_transactions`, `refunds`, `commissions`, `payout_ledger`, `pharmacy_payouts`, `rider_earnings`, atomic `claim_delivery_atomic` & `complete_delivery_atomic` RPCs)
   - `0005_communication_and_rls.sql` (`notifications`, `notification_preferences`, `device_tokens`, `support_tickets`, `reviews`, comprehensive RLS policies)
   - `0006_storage_buckets_and_policies.sql` (private buckets `customer-prescriptions`, `pharmacy-documents`, `rider-documents`, `delivery-proofs`, `profile-images` + strict folder ownership RLS)
3. **Phase 3 — Repository & Contract Architecture:**
   - Introduce `ServiceResult<T>`, `StorageContract`, `PaymentContract`, `RepositoryProvider`, `AppRuntimeConfig`.
   - Implement `SupabaseCatalogRepository`, `SupabaseOrderRepository`, `SupabasePrescriptionRepository`, `SupabaseDeliveryRepository`, `SupabaseGovernanceRepository`, `SupabaseStorageRepository`, `SupabasePaymentRepository`.
4. **Phase 4–7 — Portal Activation + Storage + Payments + Realtime/Maps/FCM:**
   - Wire all 5 portals' checkout, cart, prescription camera/gallery upload, pharmacist Rx quote, pharmacy stock & fulfillment, rider atomic pickup/GPS/real POD photo + OTP, admin KYC approval RPCs, and superadmin RBAC/audit governance.
   - Add `SupabaseRealtimeClient` & `DeviceTokenRegistrar` cleanly without inventing third-party merchant/Firebase secrets.
5. **Phase 8–9 — Hardening, Tests & Verification:**
   - Add automated unit tests covering repository mapping, multi-vendor order grouping, atomic delivery guards, payment verification rules, storage path ownership, and auth isolation.
   - Verify with clean Gradle `assembleDebug testDebugUnitTest --rerun-tasks --no-daemon`.
