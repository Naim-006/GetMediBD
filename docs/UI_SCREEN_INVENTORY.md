# GetMediBD — Complete UI Screen Inventory & Verification Tracker

**Legend:** `NOT STARTED` | `IN PROGRESS` | `IMPLEMENTED` | `VERIFIED`

---

## 0. Existing Baseline Audit Summary
- **Preserved Working Code:** `RiderDashboardActivity`, `RiderRepository`, `ActiveDeliveriesFragment`, `RiderOrdersFragment`, `RiderEarningsFragment`, `DeliveryHistoryFragment`, `ProofOfDeliveryActivity`, `RiderProfileActivity`, `RiderLocationService`, `BaseActivity`, `AppConstants`, `Validator`, `StringUtils`, `db/models/*`, `adb/ai/*`.
- **Structural Fixes Completed:** Gradle 8.4 wrapper added (fixes `HasConvention` on Gradle 9.x), AGP updated to `8.3.2` for JBR 21/`compileSdk 34`, `GetMedBDApplication.java` created, `bottom_nav_menu.xml` private icon fixed, `nav_graph.xml` package fixed, `MedicineMatcher`/`PrescriptionProcessor` imports fixed.

---

## 1. Shared Entry, Onboarding & Demo Switcher

| Portal | Screen / Flow | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Shared | Splash & Brand Intro | `SplashActivity` | `activity_splash.xml` | Launcher / Demo | `WelcomeActivity` | IMPLEMENTED | IMPLEMENTED | IMPLEMENTED | NOT STARTED |
| Shared | 4-Slide Onboarding + Permissions + Get Started | `WelcomeActivity` | `activity_welcome.xml` | `SplashActivity` / `LoginActivity` | `LoginActivity` / `MainActivity` | IN PROGRESS | IN PROGRESS | IN PROGRESS | NOT STARTED |
| Shared | Demo 5-Portal Role Selector | `PortalSelectorActivity` | `activity_portal_selector.xml` | `LoginActivity` / Portal Header | All 5 Portals | IMPLEMENTED | IMPLEMENTED | IMPLEMENTED | NOT STARTED |
| Auth | Customer Login + Guest Entry | `LoginActivity` | `activity_login.xml` | `WelcomeActivity` / Logout | `MainActivity` / `OtpVerificationActivity` | IN PROGRESS | IN PROGRESS | IN PROGRESS | NOT STARTED |
| Auth | Customer Registration | `RegisterActivity` | `activity_register.xml` | `LoginActivity` | `OtpVerificationActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Auth | OTP Verification & Password Reset | `OtpVerificationActivity`, `ForgotPasswordActivity` | `activity_otp_verification.xml`, `activity_forgot_password.xml` | `LoginActivity` / `RegisterActivity` | `MainActivity` / `LoginActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |

---

## 2. Customer Portal (`com.getmedbd.portals.customer.*`)

| Screen / Sub-screens | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Customer Host & Bottom Nav | `MainActivity` | `activity_main.xml` | `LoginActivity` / `PortalSelectorActivity` | 5 Tabs + Cart Sheet | IN PROGRESS | IN PROGRESS | IN PROGRESS | NOT STARTED |
| Home Dashboard, Location/Address Picker, Campaigns, Offers, Trending/Popular | `HomeFragment` | `fragment_home.xml` | `MainActivity` | `MedicineDetailsActivity`, `VendorStorefrontActivity`, `NotificationsActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Notification Center | `NotificationsActivity` | `activity_notifications.xml` | Header Bell | Order / Rx Details | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Search, Suggestions, Results, Filters, Sorting, Category Listing & Details | `MedicinesFragment` | `fragment_medicines.xml` | Bottom Nav Explore | `MedicineDetailsActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Medicine Details, 3D Gallery, Generic/Strength/Manufacturer, Price Compare, Alternatives | `MedicineDetailsActivity` | `activity_medicine_details.xml` | Home / Explore / Storefront | `CartBottomSheetDialogFragment`, `VendorStorefrontActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Nearby/Featured Pharmacies & Storefront (Catalog, Reviews, Info, Delivery) | `PharmaciesFragment`, `VendorStorefrontActivity` | `fragment_pharmacies.xml`, `activity_vendor_storefront.xml` | Home / Explore / Details | `MedicineDetailsActivity`, `CartBottomSheetDialogFragment` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Shopping Cart, Multi-Vendor Grouping, Saved-for-Later, Coupons | `CartBottomSheetDialogFragment`, `CartFragment` | `sheet_cart.xml`, `fragment_cart.xml` | Floating Cart Pill / Buy Now | `CheckoutActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Checkout, Address/Delivery Method/Time, bKash/Nagad/Card/COD, Success/Fail/Pending | `CheckoutActivity` | `activity_checkout.xml` | Cart | `OrderDetailsActivity`, `MainActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Prescription Landing, Capture/Preview, Processing, OCR Preview, Edit/Match/Quote, History & Details | `PrescriptionFragment`, `PrescriptionDetailsActivity` | `fragment_prescription.xml`, `activity_prescription_details.xml` | Bottom Nav Rx / Home Banner | Cart / Order | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| My Orders (Active/Completed/Cancelled), Timeline, Live Map/Tracking, Rider Contact, OTP, Cancel/Refund, Review, Invoice | `OrdersFragment`, `OrderDetailsActivity` | `fragment_orders.xml`, `activity_order_details.xml` | Bottom Nav Orders | `OrderDetailsActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Profile Dashboard, Edit Profile, Addresses, Wishlist/Recently Viewed, Reviews, Preferences, Help/FAQ/Support/Legal, Logout | `ProfileFragment`, `AddressActivity`, `WishlistFragment`, `ReviewsFragment`, `CustomerInfoActivity` | `fragment_profile.xml`, `activity_address.xml`, `fragment_wishlist.xml`, `fragment_reviews.xml`, `activity_customer_info.xml` | Bottom Nav Profile | Sub-screens / `LoginActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |

---

## 3. Pharmacy Portal (`com.getmedbd.portals.pharmacy.*`)

| Screen / Sub-screens | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Pharmacy Welcome, Login, Multi-Step Registration & Approval Status | `PharmacyOnboardingActivity` | `activity_pharmacy_onboarding.xml` | `PortalSelectorActivity` / Profile | `PharmacyDashboardActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Pharmacy Host & Nav + Dashboard Overview (KPIs, Alerts, Activity, Date Filter, Notifications) | `PharmacyDashboardActivity`, `PharmacyOverviewFragment` | `activity_pharmacy_dashboard.xml`, `fragment_pharmacy_overview.xml` | `PortalSelectorActivity` | 5 Tabs + `PharmacyProfileActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Order Management (Status Filters, Accept/Reject+Reason, Prep Status, Timeline, Pickup Readiness) | `PharmacyOrdersFragment`, `PharmacyOrderDetailActivity` | `fragment_pharmacy_orders.xml`, `activity_pharmacy_order_detail.xml` | Pharmacy Nav | Order Detail | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Inventory & Catalog (Search/Filter, Add/Edit Med, Stock/Batch/Expiry, Low/Out-of-Stock, Bulk/Import) | `InventoryFragment`, `PharmacyMedicinesFragment` | `fragment_pharmacy_inventory.xml`, `fragment_pharmacy_medicines.xml` | Pharmacy Nav | Add/Edit Sheet | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Prescription Inbox (Viewer, Extracted Meds, Stock Check, Alternative, Quote, Approve/Reject) | `PharmacyPrescriptionsFragment` | `fragment_pharmacy_prescriptions.xml` | Pharmacy Overview / Orders | Rx Review Sheet | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Analytics, Promotions, Payments/Transactions/Payouts, Reviews+Reply, Profile/Hours/Coverage/Staff/Settings | `EarningsFragment`, `PharmacyReviewsFragment`, `PharmacyProfileActivity` | `fragment_pharmacy_analytics.xml`, `fragment_pharmacy_reviews.xml`, `activity_pharmacy_profile.xml` | Pharmacy Nav / Header | Sub-sheets | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |

---

## 4. Rider Portal (`com.getmedbd.portals.rider.*`)

| Screen / Sub-screens | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Rider Onboarding, Registration, Vehicle & Document Verification Status | `RiderOnboardingActivity` | `activity_rider_onboarding.xml` | `PortalSelectorActivity` / Profile | `RiderDashboardActivity` | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Rider Dashboard (Online Toggle, KPIs, 5-Tab Nav) | `RiderDashboardActivity` | `activity_rider_dashboard.xml` | `PortalSelectorActivity` | Active, Requests, Earnings, History, Profile | IMPLEMENTED | IMPLEMENTED | IMPLEMENTED | NOT STARTED |
| Active Delivery (Stepper, Maps Nav, Call, Pickup OTP, Transit, Failure/Return) | `ActiveDeliveriesFragment` | `fragment_active_deliveries.xml` | Rider Nav | `ProofOfDeliveryActivity` | IMPLEMENTED | IN PROGRESS | IMPLEMENTED | NOT STARTED |
| Delivery Requests (Accept/Reject) | `RiderOrdersFragment` | `fragment_rider_orders.xml` | Rider Nav | `ActiveDeliveriesFragment` | IMPLEMENTED | IMPLEMENTED | IMPLEMENTED | NOT STARTED |
| Proof of Delivery (Delivery OTP, Photo Proof, COD Confirm, Completion) | `ProofOfDeliveryActivity` | `activity_proof_of_delivery.xml` | `ActiveDeliveriesFragment` | `RiderDashboardActivity` | IMPLEMENTED | IMPLEMENTED | IMPLEMENTED | NOT STARTED |
| Earnings, Payouts, Delivery History & Details | `RiderEarningsFragment`, `DeliveryHistoryFragment` | `fragment_rider_earnings.xml`, `fragment_delivery_history.xml` | Rider Nav | Trip Detail Dialog | IMPLEMENTED | IN PROGRESS | IMPLEMENTED | NOT STARTED |
| Rider Profile, Vehicle, Documents, Ratings, Availability, Support, Settings | `RiderProfileActivity` | `activity_rider_profile.xml` | Header Profile Icon | Sub-sheets | IMPLEMENTED | IN PROGRESS | IMPLEMENTED | NOT STARTED |

---

## 5. Admin Portal (`com.getmedbd.portals.admin.*`)

| Screen / Sub-screens | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Admin Host, Login/Welcome/Access Guard & Operations Overview | `AdminDashboardActivity`, `AdminOverviewFragment` | `activity_admin_dashboard.xml`, `fragment_admin_overview.xml` | `PortalSelectorActivity` | All Admin Modules | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Pharmacy Management (List, Search/Filter, Details, KYC Docs, Approve/Reject/Suspend, History) | `AdminPharmaciesFragment` | `fragment_admin_list.xml` | Admin Nav | Detail Sheet | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Rider & Customer Management (Search, Verification, Restrict/Suspend, Histories) | `UsersFragment` | `fragment_admin_users.xml` | Admin Nav | Detail Sheet | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Order & Rx Operations (Filters, Rider Assignment, Cancel/Refund/Dispute, Rx Audit) | `AdminOrdersFragment`, `AdminPrescriptionsFragment` | `fragment_admin_list.xml` | Admin Nav | Order Detail Sheet | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Marketplace Operations (Catalog, Categories/Brands, Coupons/Promos, Reviews, Complaints/Tickets) | `AdminMedicinesFragment`, `ComplaintsFragment` | `fragment_admin_list.xml` | Admin Nav | Action Dialogs | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Payments, Reports (Revenue/Order/Pharmacy/Rider/Customer) & Admin Settings | `PaymentsFragment`, `ReportsFragment` | `fragment_admin_reports.xml` | Admin Nav | Report Preview | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |

---

## 6. SuperAdmin Portal (`com.getmedbd.portals.superintendent.*`)

| Screen / Sub-screens | Activity / Fragment | XML Layout | Entry Point | Destination | Status | Interaction | Demo Data | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| SuperAdmin Host & Global Platform Overview (Analytics, Health, Activity, Critical Alerts) | `SuperAdminDashboardActivity`, `SuperOverviewFragment` | `activity_superadmin_dashboard.xml`, `fragment_super_overview.xml` | `PortalSelectorActivity` | All Governance Tabs | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Users, Admin Directory (Create/Edit/Deactivate with Confirm) & RBAC Matrix | `AdminsFragment`, `PermissionsFragment` | `fragment_super_admins.xml`, `fragment_super_permissions.xml` | SuperAdmin Nav | Confirm Dialogs | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Marketplace Config, Commission/Fees, Finance, Payouts, Refunds & Export Reports | `SettingsFragment` | `fragment_super_settings.xml` | SuperAdmin Nav | Confirm Dialogs | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
| Security Events, Audit Logs, Feature Flags, Maintenance Mode, Policy & Profile | `SecurityFragment`, `AuditFragment` | `fragment_super_audit.xml` | SuperAdmin Nav | Detail Dialogs | NOT STARTED | NOT STARTED | NOT STARTED | NOT STARTED |
