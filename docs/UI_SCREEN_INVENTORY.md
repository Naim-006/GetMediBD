# GetMediBD — Complete UI Screen Inventory & Architecture Alignment

**Legend:** `IMPLEMENTED` (wired to real demo state & navigation) | `BUILD VERIFIED` (compiled via Gradle)

---

## 1. Shared Entry, Onboarding & Switcher
| Screen / Flow | Activity / Fragment | UI Layout / Builder | Entry Point | Destination | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Splash & Brand Intro | `SplashActivity` | `activity_splash.xml` | Launcher | `WelcomeActivity` | IMPLEMENTED |
| 4-Slide Onboarding & Permission Sheets | `WelcomeActivity` | `activity_welcome.xml` | `SplashActivity` | `LoginActivity` / `MainActivity` | IMPLEMENTED |
| Demo 5-Portal Role Selector | `PortalSelectorActivity` | `activity_portal_selector.xml` | `Portals ▾` / Profile | All 5 Portals | IMPLEMENTED |
| Login + Guest Browse + Registration + OTP + Reset | `LoginActivity`, `RegisterActivity`, `OtpVerificationActivity`, `ForgotPasswordActivity` | `activity_login.xml`, `activity_register.xml`, `activity_otp_verification.xml`, `activity_forgot_password.xml` | `WelcomeActivity` / Logout | `MainActivity` | IMPLEMENTED |

---

## 2. Customer Portal (`MainActivity` — 5-Tab Preserved Dock)
| Screen / Sub-screens | Activity / Fragment | UI Layout / Builder | Entry Point | Destination | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Customer Host, Preserved 5-Tab Dock & Maintenance Banner | `MainActivity` | `activity_main.xml` | Auth / Portal Switcher | 5 Tabs + `CartBottomSheetDialogFragment` | IMPLEMENTED |
| Home Dashboard, Location Picker, Campaigns, Bento Grid, Pharmacies | `HomeFragment` | `fragment_home.xml`, `sheet_location_picker.xml` | Dock Tab 1 (`Home`) | `MedicineDetailsActivity`, `VendorStorefrontActivity`, `NotificationsActivity` | IMPLEMENTED |
| Notification Center | `NotificationsActivity` | `activity_notifications.xml` | Home Bell | Mark-Read State | IMPLEMENTED |
| Search, Categories, Filter & Sort | `MedicinesFragment` | `fragment_medicines.xml`, `sheet_filter_sort.xml` | Dock Tab 2 (`Explore`) | `MedicineDetailsActivity` | IMPLEMENTED |
| Medicine Details (3D Stage + `Overview` / `Compare` / `Clinical Info` Tabs) | `MedicineDetailsActivity` | `activity_medicine_details.xml` | Home / Explore / Storefront | `CartBottomSheetDialogFragment`, `VendorStorefrontActivity` | IMPLEMENTED |
| Pharmacy Directory & Storefront (`Catalog`, `Reviews`, `Info`) | `PharmaciesFragment`, `VendorStorefrontActivity` | `fragment_pharmacies.xml`, `activity_vendor_storefront.xml` | Home / Details | `MedicineDetailsActivity` | IMPLEMENTED |
| Multi-Vendor Cart, Saved-for-Later, Coupons & Checkout | `CartBottomSheetDialogFragment`, `CartFragment`, `CheckoutActivity` | `sheet_cart.xml`, `fragment_cart.xml`, `activity_checkout.xml` | Floating Cart / Buy Now | `OrderDetailsActivity` | IMPLEMENTED |
| Prescription Capture, OCR Review & Details | `PrescriptionFragment`, `PrescriptionDetailsActivity` | `fragment_prescription.xml`, `activity_prescription_details.xml` | Dock Tab 3 (`Rx Scan`) | Cart / Quote History | IMPLEMENTED |
| Orders (`All`, `Active`, `Completed`, `Cancelled`) & Tracking Details | `OrdersFragment`, `OrderDetailsActivity` | `fragment_orders.xml`, `activity_order_details.xml` | Dock Tab 4 (`Orders`) | Invoice / Review / Cancel | IMPLEMENTED |
| Grouped Profile, Addresses, Wishlist/Recent, Reviews, Help/FAQ/Legal | `ProfileFragment`, `AddressActivity`, `WishlistFragment`, `ReviewsFragment`, `CustomerInfoActivity` | `fragment_profile.xml`, `activity_address.xml`, `fragment_wishlist.xml`, `fragment_reviews.xml`, `activity_customer_info.xml` | Dock Tab 5 (`Profile`) | Sub-screens / `LoginActivity` | IMPLEMENTED |

---

## 3. Pharmacy Portal (`PharmacyDashboardActivity` — 4-Tab Dock)
| Screen / Sub-screens | Activity / Fragment | UI Layout / Builder | Entry Point | Destination | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Pharmacy Host & Overview (Branch Switcher, KPIs, Alerts, Quick Rx/Stock Jumps) | `PharmacyDashboardActivity`, `PharmacyOverviewFragment` | `activity_pharmacy_dashboard.xml`, `PortalUiHelper` | `PortalSelectorActivity` | 4 Bottom Tabs + Profile | IMPLEMENTED |
| Orders Queue & Fulfillment Detail (Timeline + Rider Queue Sync) | `PharmacyOrdersFragment`, `PharmacyOrderDetailActivity` | `PortalUiHelper`, `activity_pharmacy_order_detail.xml` | Dock Tab 2 (`Orders`) | `RiderRepository` Queue | IMPLEMENTED |
| Unified Inventory & Catalog (`All`, `Low`, `Out`, `Expiring Soon`, `Cold-Chain`, `+ Add SKU`) | `InventoryFragment` (catalog unified; `PharmacyMedicinesFragment` preserved) | `PortalUiHelper` | Dock Tab 3 (`Inventory`) | Live Catalog Sync | IMPLEMENTED |
| Business Hub (`Rx Desk`, `Earnings & Promos`, `Reviews`, `Settings`) | `PharmacyBusinessFragment`, `PharmacyPrescriptionsFragment`, `EarningsFragment`, `PharmacyReviewsFragment` | `PortalUiHelper` | Dock Tab 4 (`Business`) | Customer Rx/Cart/Reviews | IMPLEMENTED |
| Pharmacy Profile, Compliance, Hours, Staff & Onboarding | `PharmacyProfileActivity`, `PharmacyOnboardingActivity` | `PortalUiHelper`, `activity_pharmacy_onboarding.xml` | Header / Business Settings | `LoginActivity` | IMPLEMENTED |

---

## 4. Rider Portal (`RiderDashboardActivity` — 5-Tab Bottom Navigation)
| Screen / Sub-screens | Activity / Fragment | UI Layout / Builder | Entry Point | Destination | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Rider Home (Active Delivery Priority + Quick Requests Jump + Issue Return) | `RiderDashboardActivity`, `ActiveDeliveriesFragment` | `activity_rider_dashboard.xml`, `fragment_active_deliveries.xml` | Nav Tab 1 (`Home`) | `ProofOfDeliveryActivity` / `Deliveries` | IMPLEMENTED |
| Incoming Delivery Requests | `RiderOrdersFragment` | `fragment_rider_orders.xml` | Nav Tab 2 (`Deliveries`) | `ActiveDeliveriesFragment` | IMPLEMENTED |
| Earnings & COD Remittance | `RiderEarningsFragment` | `fragment_rider_earnings.xml` | Nav Tab 3 (`Earnings`) | Settlement Confirmation | IMPLEMENTED |
| Delivery History & Trip Detail Dialog | `DeliveryHistoryFragment`, `DeliveryHistoryAdapter` | `fragment_delivery_history.xml` | Nav Tab 4 (`History`) | Trip Detail Dialog | IMPLEMENTED |
| Rider Profile Tab, Full Vehicle/License Editor & Onboarding | `RiderProfileFragment`, `RiderProfileActivity`, `RiderOnboardingActivity` | `PortalUiHelper`, `activity_rider_profile.xml`, `activity_rider_onboarding.xml` | Nav Tab 5 (`Profile`) | `LoginActivity` | IMPLEMENTED |

---

## 5. Admin Portal (`AdminDashboardActivity` — 5-Tab Dock + Grouped Sub-Tabs)
| Primary Dock Tab | Host / Child Fragments | Secondary Sub-Tabs | Status |
| :--- | :--- | :--- | :--- |
| Overview | `AdminOverviewFragment` | Ops KPIs, Pending KYC Alerts, Recent Activity, Logout | IMPLEMENTED |
| Orders | `AdminSectionHosts.OrdersHostFragment` | `Orders Queue` (`AdminOrdersFragment`) \| `Rx Compliance Audit` (`AdminPrescriptionsFragment`) | IMPLEMENTED |
| Directory | `AdminSectionHosts.DirectoryHostFragment` | `Pharmacies KYC` (`AdminPharmaciesFragment`) \| `Customers & Riders` (`UsersFragment`) | IMPLEMENTED |
| Market | `AdminSectionHosts.MarketHostFragment` | `Catalog & Coupons` (`AdminMedicinesFragment`) \| `Payments & COD` (`PaymentsFragment`) | IMPLEMENTED |
| Support | `AdminSectionHosts.SupportHostFragment` | `Disputes & Reviews` (`ComplaintsFragment`) \| `Analytics Reports` (`ReportsFragment`) | IMPLEMENTED |

---

## 6. SuperAdmin Portal (`SuperAdminDashboardActivity` — 4-Tab Dock + Grouped Governance)
| Primary Dock Tab | Host / Child Fragments | Secondary Sub-Tabs | Status |
| :--- | :--- | :--- | :--- |
| Overview | `SuperOverviewFragment` | Executive GMV, Commission %, Maintenance Status, Security Feed | IMPLEMENTED |
| Access | `SuperAdminSectionHosts.AccessHostFragment` | `Admins & Users` (`AdminsFragment`) \| `RBAC Permissions` (`PermissionsFragment`) | IMPLEMENTED |
| Finance | `SuperAdminSectionHosts.FinanceHostFragment` | `Fees & Gateways` (`SettingsFragment`) \| `Global Analytics` (`ReportsFragment`) | IMPLEMENTED |
| System | `SuperAdminSectionHosts.SystemHostFragment` | `Security & Flags` (`SecurityFragment`) \| `Audit Trail` (`AuditFragment`) | IMPLEMENTED |
