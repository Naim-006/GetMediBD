# GetMediBD — Security & Row-Level Security (RLS) Audit

## 1. Threat Model & Enforcement Layers

| Threat / Vector | Protection Implemented | Location |
| :--- | :--- | :--- |
| Privilege Escalation via client `user_metadata` or UI role toggle | Public signup trigger restricts `requested_role` to `'customer' | 'pharmacy' | 'rider'` and initializes Pharmacy/Rider as `'pending'`. Privileged roles require server-side assignment & `admin_permissions`. | `0001_identity_and_governance.sql` (`handle_new_auth_user`, `get_my_access_context`) |
| Client tampering with `phone_verified` | Database BEFORE UPDATE trigger `protect_profile_security_columns()` forces `phone_verified` immutable to `authenticated` role and resets to `false` if `phone_e164` changes. | `0001_identity_and_governance.sql` |
| Service-role secret leakage | APK uses ONLY `BuildConfig.SUPABASE_ANON_KEY` (`local.properties`). Zero `service_role` keys exist anywhere in app resources or source code. | `app/build.gradle`, `SupabaseAccessService.java` |
| Cross-pharmacy order / inventory snooping | `orders`, `pharmacy_order_assignments`, `pharmacy_inventory`, `inventory_transactions`, `commissions`, `pharmacy_payouts` enforce `pharmacy_id = public.my_pharmacy_id()`. | `0002`, `0003`, `0004` |
| Double-claiming same delivery by 2 concurrent riders | `claim_delivery_atomic(p_delivery_id)` performs conditional atomic `UPDATE ... WHERE status = 'AVAILABLE' AND rider_id IS NULL`. | `0004_delivery_and_finance.sql` |
| Client-side payment status tampering / `"1234"` OTP bypass | Client inserts payments only as `status = 'initiated'`. `complete_delivery_atomic()` checks server `delivery_otp` strictly (no `"1234"` backdoor). | `0004_delivery_and_finance.sql` |
| Unauthenticated exposure of Rx / NID / License scans | All 5 Storage buckets are `public = false` (`10 MB` limit, strict MIME allowlist) with first-folder UID matching `(storage.foldername(name))[1] = auth.uid()::text`. | `0006_storage_buckets_and_policies.sql` |

## 2. Verification Status
- Schema & RLS SQL syntax checked manually for idempotency and non-recursive `SECURITY DEFINER` predicates.
- **Status:** `IMPLEMENTED — NOT VERIFIED AGAINST LIVE SUPABASE` until `0001..0006` are executed in Supabase SQL Editor and exercised with two distinct test accounts per role.
