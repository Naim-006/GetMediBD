# GetMediBD — Production Backend Schema & Migrations

All schema migrations live sequentially under `supabase/migrations/` and replace overwriting the legacy monolithic `supabase.sql.txt`.

## Migration Order

| Migration | Scope | Core Tables & RPCs |
| :--- | :--- | :--- |
| [0001_identity_and_governance.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0001_identity_and_governance.sql) | Identity, RBAC & KYC | `profiles`, `user_roles`, `account_status`, `admin_permissions`, `pharmacies`, `pharmacy_branches`, `riders`, `rider_applicants`, `verification_documents`, `approval_requests`, `auth_audit_events`, `get_my_access_context()`, `review_partner_kyc()` |
| [0002_catalog_and_inventory.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0002_catalog_and_inventory.sql) | Catalog, Stock & Customer Prefs | `medicine_categories`, `medicines`, `medicine_images`, `pharmacy_inventory`, `inventory_transactions`, `customer_addresses`, `customer_preferences`, `favorites`, `adjust_pharmacy_stock_atomic()` |
| [0003_carts_orders_and_prescriptions.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0003_carts_orders_and_prescriptions.sql) | Carts, Orders & Prescriptions | `carts`, `cart_items`, `orders`, `order_items`, `order_status_history`, `pharmacy_order_assignments`, `prescriptions`, `prescription_items`, `prescription_quotes`, `prescription_attachments`, `checkout_cart_multi_vendor()` |
| [0004_delivery_and_finance.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0004_delivery_and_finance.sql) | Dispatch, Finance & Ledger | `platform_settings`, `deliveries`, `rider_assignments`, `rider_locations`, `delivery_status_history`, `delivery_proofs`, `payments`, `payment_transactions`, `refunds`, `commissions`, `payout_ledger`, `pharmacy_payouts`, `rider_earnings`, `claim_delivery_atomic()`, `complete_delivery_atomic()` |
| [0005_communication_and_rls.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0005_communication_and_rls.sql) | Notifications, Support & Realtime | `notifications`, `notification_preferences`, `device_tokens`, `support_tickets`, `reviews`, `supabase_realtime` publication |
| [0006_storage_buckets_and_policies.sql](file:///d:/getmedibd-mobile/sketch%20-1/supabase/migrations/0006_storage_buckets_and_policies.sql) | Private Media Storage | Buckets: `customer-prescriptions`, `pharmacy-documents`, `rider-documents`, `delivery-proofs`, `profile-images` |
