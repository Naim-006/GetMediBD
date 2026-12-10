# GetMediBD — Production Readiness Assessment

**Last Audited:** 2026-12-09  
**Latest Verified Build:** Check latest `gradlew.bat assembleDebug testDebugUnitTest --rerun-tasks --no-daemon` run below.

---

## 1. Summary of Production Hardening Completed

1. **Separated Production vs. Demo Behavior:** Introduced `AppRuntimeConfig`, `ServiceResult<T>`, and `RepositoryProvider`. Production mode hides checkout failure/pending simulation buttons, disables quick demo OCR prefill, removes `"1234"` OTP bypasses, and strips OTP hint leaks from Rider POD inputs.
2. **Real Versioned SQL Architecture:** Created `supabase/migrations/0001..0006` with normalized tables (`order_items`, `pharmacy_inventory`, `inventory_transactions`, `payments`, `commissions`, `rider_locations`, `delivery_proofs`, `verification_documents`, `approval_requests`, `admin_permissions`, `device_tokens`), non-recursive `SECURITY DEFINER` RLS checks, and transaction-safe atomic RPCs (`checkout_cart_multi_vendor`, `claim_delivery_atomic`, `complete_delivery_atomic`, `adjust_pharmacy_stock_atomic`, `review_partner_kyc`).
3. **Private Document Vault & Real Uploads:** Created `SupabaseStorageRepository` with MIME (`jpg/png/webp/pdf`) and `10 MB` validation, uploading camera/gallery picks for Prescriptions, Pharmacy KYC, Rider KYC, and Proof of Delivery.
4. **Proactive JWT Refresh & Server RBAC:** Added `AuthSessionManager.getValidAccessTokenSync()` for background repositories and wired server `admin_permissions` into `get_my_access_context()`.

## 2. Known Limitations & Remaining External Work

- **Live Backend Verification Pending:** `0001..0006` migrations and end-to-end client-to-Supabase tests on physical/emulator devices have not yet been executed against the hosted database from this environment.
- **Digital Payment Webhooks Missing:** Client initiates `public.payments` sessions safely without self-confirming payment, but external Supabase Edge Functions with merchant credentials are still required to complete `bKash`/`Nagad`/`SSLCommerz` redirects and server webhook verification.
- **FCM & Google Maps Key:** `PushNotificationRegistrar` writes tokens to `device_tokens`, but requires `google-services.json` + Firebase SDK dependency to generate tokens; `RiderLocationService` uses Android `LocationManager` + Google Maps intent navigation rather than an embedded `MapView` until a Maps SDK key is configured.
- **Residual Demo Data Compatibility:** `DemoEcosystemRepository` remains intact as a shared in-memory reactive state store and development demo fallback when `local.properties` Supabase credentials are absent.
