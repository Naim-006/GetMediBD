# GetMediBD — Information Architecture (IA)

This document defines the commercial information architecture across all five portals of the GetMediBD Android application (`Java + XML`), separating **Primary Bottom Navigation**, **Secondary Section Navigation**, and **Contextual Detail / Modal Flows**.

---

## 1. Shared Entry, Onboarding & Demo Switcher
| Stage | Screen | Entry Point | Exit / Destination |
| :--- | :--- | :--- | :--- |
| Launch | `SplashActivity` | Android Launcher | `WelcomeActivity` |
| Onboarding | `WelcomeActivity` | `SplashActivity` | `LoginActivity` / `MainActivity` (Guest) / `PortalSelectorActivity` |
| Auth | `LoginActivity` | `WelcomeActivity` / Portal Logout | `OtpVerificationActivity` / `RegisterActivity` / `ForgotPasswordActivity` / Guest -> `MainActivity` |
| Auth Verification | `OtpVerificationActivity` | `LoginActivity` / `RegisterActivity` | `MainActivity` |
| Password Recovery | `ForgotPasswordActivity` | `LoginActivity` | `LoginActivity` |
| Role Switcher (Dev/Demo) | `PortalSelectorActivity` | Top Header `Portals ▾` / Profile Menus | Customer / Pharmacy / Rider / Admin / SuperAdmin Dashboards |

---

## 2. Customer Portal (`MainActivity` — Preserved 5-Tab State)
**Primary Purpose:** Discover → Compare Pharmacies → Cart → Checkout → Order & Track → Review

### Primary Bottom Navigation (`FloatingGlassBottomNav`)
1. **Home** (`HomeFragment`) — Dhaka zone pill, campaigns, quick Rx banner, asymmetric bento grid, verified pharmacies carousel.
2. **Explore** (`MedicinesFragment`) — Search bar, recent searches, category pills, filter & sort bottom sheet, 2-col product grid.
3. **Rx Scan** (`PrescriptionFragment`) — Simulated Rx camera/gallery capture, OCR extraction review, pharmacy matching, and submission history.
4. **Orders** (`OrdersFragment`) — Segmented tabs (`All`, `Active`, `Completed`, `Cancelled`) synced live with Pharmacy & Rider states.
5. **Profile** (`ProfileFragment`) — Grouped into **Care & Orders**, **Preferences**, and **Support & Account**.

### Secondary & Contextual Screens
- **Product Discovery & Details:**
  - `MedicineDetailsActivity` -> 3D interactive stage + 3 segmented content tabs: `Overview` (pack selector, selected seller shortcut, alternatives), `Compare (N)` (multi-vendor price & ETA comparison), `Clinical Info` (composition, manufacturer, storage, batch/expiry).
  - `VendorStorefrontActivity` -> 3 tabs (`Catalog`, `Reviews`, `Info & Delivery`).
  - `NotificationsActivity` (from `HomeFragment` bell).
- **Cart & Checkout:**
  - `CartBottomSheetDialogFragment` & `CartFragment` (vendor-grouped cart, Saved for Later, coupons `MEDI10`/`WELCOME50`/`DHAKA25`).
  - `CheckoutActivity` (address picker, express vs priority delivery, time slot, `bKash`/`Nagad`/`Card`/`COD`, simulated outcomes).
- **Orders & Prescriptions Details:**
  - `OrderDetailsActivity` (animated `OrderTimelineView`, simulated rider tracking, delivery OTP, cancel/refund, review, invoice).
  - `PrescriptionDetailsActivity` (detected Rx lines, pharmacist quote review, Add Quoted Items to Cart).
- **Profile Sub-Destinations:**
  - `AddressActivity` (Dhaka zone primary picker, Add/Edit address).
  - `WishlistFragment` (`Saved Wishlist` | `Recently Viewed` pushed onto `MainActivity` back stack).
  - `ReviewsFragment` (`Verified Reviews` + Write Review dialog pushed onto `MainActivity` back stack).
  - `CustomerInfoActivity` (`FAQ` accordion, `Support`, `Report Issue`, `Legal & About`).

---

## 3. Pharmacy Portal (`PharmacyDashboardActivity` — 4-Tab Dock)
**Primary Purpose:** Daily Dhaka Branch Fulfillment & Stock Control

### Primary Bottom Dock (`hide`/`show` State Preserved)
1. **Dashboard** (`PharmacyOverviewFragment`) — Active branch switcher, Date range filter (`Today`, `7 Days`, `30 Days`), KPIs, urgent low-stock alerts, incoming queue, quick jumps to `Rx Desk` & `Inventory`.
2. **Orders** (`PharmacyOrdersFragment`) — Search + branch toggle + status filters (`All`, `New Order`, `Pending Rx`, `Accepted`, `Preparing`, `Ready for Rider`, `Delivered`, `Cancelled`).
3. **Inventory** (`InventoryFragment` — unified with Catalog actions) — Filters (`All`, `Low Stock`, `Out of Stock`, `Expiring Soon`, `Cold-Chain`), `+ Add Medicine` SKU modal, `Edit Price`, `-1 / +10` stock adjustments, CSV Import/Export UI.
4. **Business** (`PharmacyBusinessFragment`) — Secondary segmented tabs:
   - `Rx Desk` (`PharmacyPrescriptionsFragment` — review, note, quote, verify, reject)
   - `Earnings` (`EarningsFragment` — revenue/commission breakdown, settlements, promos/coupons)
   - `Reviews` (`PharmacyReviewsFragment` — branch ratings & patient replies)
   - `Settings` -> links cleanly to `PharmacyProfileActivity` & `PharmacyOnboardingActivity`.

### Contextual Detail & Setup Screens
- `PharmacyOrderDetailActivity` (Order items, timeline, Accept / Prepare / Ready for Rider -> pushes to `RiderRepository`, Reject Reason dialog).
- `PharmacyProfileActivity` (Hours, Holiday toggle, Coverage & Min Order `৳`, Branch Staff, Support, Logout).
- `PharmacyOnboardingActivity` (4-step KYC enrollment & DGDA/PCB doc status simulation).

---

## 4. Rider Portal (`RiderDashboardActivity` — 5-Tab Bottom Navigation)
**Primary Purpose:** Immediate Active Delivery Execution -> Requests -> Earnings -> History -> Compliance

### Primary Bottom Navigation (`rider_bottom_nav_menu.xml`)
1. **Home** (`ActiveDeliveriesFragment`) — Prioritizes active delivery lifecycle (`Pickup OTP` -> `In Transit` -> `Proof of Delivery`), Maps nav, Call Customer/Pharmacy, Delivery Issue / Return flow, or 1-tap `View Incoming Requests →` when idle.
2. **Deliveries** (`RiderOrdersFragment`) — Accept / Reject incoming `Ready for Rider` dispatches.
3. **Earnings** (`RiderEarningsFragment`) — Weekly total, today's trips, COD Cash-in-Hand remittance confirmation.
4. **History** (`DeliveryHistoryFragment`) — Completed deliveries + tap-to-inspect Trip Detail dialog.
5. **Profile** (`RiderProfileFragment`) — Duty & KYC summary, quick links to `RiderProfileActivity` (Vehicle/NID/License editor), `RiderOnboardingActivity`, Portal Switcher & Logout.

---

## 5. Admin Portal (`AdminDashboardActivity` — 5-Tab Dock)
**Primary Purpose:** Marketplace Operations & Compliance Triage

### Primary Bottom Dock & Secondary Host Tabs
1. **Overview** (`AdminOverviewFragment`) — GMV, Active Orders, Customer/Pharmacy/Rider KPIs, Pending KYC queue, System Alerts feed.
2. **Orders** (`AdminSectionHosts.OrdersHostFragment`) — `Orders Queue` (`AdminOrdersFragment`: Assign Rider, Cancel & Refund override) | `Rx Compliance Audit` (`AdminPrescriptionsFragment`).
3. **Directory** (`AdminSectionHosts.DirectoryHostFragment`) — `Pharmacies KYC` (`AdminPharmaciesFragment`: Approve/Reject/Suspend/Reinstate + Docs review) | `Customers & Riders` (`UsersFragment`: Customer restriction, Rider KYC approval).
4. **Market** (`AdminSectionHosts.MarketHostFragment`) — `Catalog & Coupons` (`AdminMedicinesFragment`: Master SKU audit, Featured pins, Coupon toggle) | `Payments & COD` (`PaymentsFragment`).
5. **Support** (`AdminSectionHosts.SupportHostFragment`) — `Disputes & Reviews` (`ComplaintsFragment`: Refunds/Escalation, Review moderation) | `Analytics Reports` (`ReportsFragment`).

---

## 6. SuperAdmin Portal (`SuperAdminDashboardActivity` — 4-Tab Dock)
**Primary Purpose:** Sensitive Platform Economics, IAM Permissions & System Security

### Primary Bottom Dock & Secondary Host Tabs
1. **Overview** (`SuperOverviewFragment`) — Executive GMV, Commission %, Active Admins, Global Posture (Maintenance Flag), Security Feed.
2. **Access** (`SuperAdminSectionHosts.AccessHostFragment`) — `Admins & Users` (`AdminsFragment`: Create/Edit/Deactivate Admins with confirmation) | `RBAC Permissions` (`PermissionsFragment`).
3. **Finance** (`SuperAdminSectionHosts.FinanceHostFragment`) — `Fees & Gateways` (`SettingsFragment`: Commission %, Express/Cold-Chain fees with confirmation, bKash/Nagad/COD flags) | `Global Analytics` (`ReportsFragment`).
4. **System** (`SuperAdminSectionHosts.SystemHostFragment`) — `Security & Flags` (`SecurityFragment`: AI OCR/Cold-Chain feature flags, Global Maintenance Mode banner with confirmation) | `Audit Trail` (`AuditFragment`).
