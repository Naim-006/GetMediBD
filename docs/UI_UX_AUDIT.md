# GetMediBD — Phase 0 UI/UX & Structural Audit

This audit evaluates the existing screens against the production UX and Design System requirements before Phase 2–9 execution.

---

## 1. Visual & Design System Findings
| Issue | Current Implementation | Target Commercial Fix |
| :--- | :--- | :--- |
| **Default Dark Glassmorphism** | `ThemeManager` defaults to Dark Botanical (`#061510`) with `AmbientBokehView` drifting orbs & `BlurView` overlays on auth/dock/details. | Switch default to **Clean Light Mode** (`#F7F9F8` soft neutral canvas, `#FFFFFF` structured cards, `#116A4B` Emerald primary, `#DCE5DF` `1dp` borders, zero distracting bokeh/heavy blur). |
| **Floating Elements & Heavy Shadows** | Floating detached bottom pill dock (`FloatingGlassBottomNav`) + Go-To-Cart floating pill can overlap lower scroll cards. | Standard **clean anchored `BottomNavigationView`** (with hairline top divider `#DCE5DF`) + sticky bottom checkout/cart bar integrated cleanly above the nav or in scaffold so zero content gets hidden. |
| **Product Visuals in Cards & Details** | `Product3DSnapshotCache` + `Pharmaceutical3DStageView` generate custom vector bitmaps (`vial`, `jar`, `blister`, etc.) inside large stages. | Keep crisp product thumbnails cleanly framed inside proportional `100dp`–`120dp` studio cards; reserve `Glide` remote URL loading for real product images when catalog endpoints connect, with clean placeholder icons/renders. |
| **Mixed UI Builders** | Customer uses XML layouts + ViewBinding; Pharmacy/Admin/SuperAdmin use programmatic `PortalUiHelper`; Rider uses older `card_background` XML + AppCompatActivity. | Standardize reusable XML components/styles (`Widget.GetMediBD.Card`, `PrimaryButton`, `SecondaryButton`, `SearchBar`, `StatusBadge`, `StateView` for Loading/Empty/Error) and align all 5 portals cleanly onto the unified design system. |

---

## 2. Navigation, Entry & Portal Isolation Findings
| Issue | Current Implementation | Target Commercial Fix |
| :--- | :--- | :--- |
| **Entry Flow** | App launches `SplashActivity -> WelcomeActivity` (4-slide onboarding carousel) `-> LoginActivity` with visible `"Portals ▾"` switcher. | Replace launch Welcome experience with clean **Role Selection Welcome Screen**: 4 visible cards (**1. Customer**, **2. Explore as Guest**, **3. Pharmacy**, **4. Rider**) + **5-tap hidden logo gesture** revealing **Admin Login** and **Super Admin Login**. |
| **Cross-Portal Jumping** | `PortalSelectorActivity` + header `"Portals ▾"` buttons open any portal freely. | **Remove open portal switching**. Every portal requires authentic login & server-resolved role check (`BaseActivity` role guard rejects unauthorized access & deep links). |
| **Customer Primary Nav** | Currently `Home`, `Explore`, `Rx Scan`, `Orders`, `Profile`. | Match exact spec hierarchy: `Home`, `Categories` (Catalog Search & Category Browsing), `Prescription`, `Orders`, `Profile`. |
| **Pharmacy Navigation** | `PharmacyDashboardActivity` uses custom 4-tab `LinearLayout` dock; `PharmacyProfileActivity` & `PharmacyOnboardingActivity` exist separately; `PharmacyMedicinesFragment` still exists alongside unified `InventoryFragment`. | Clean 4-tab `BottomNavigationView`: **Dashboard**, **Orders**, **Inventory** (remove unused duplicate `PharmacyMedicinesFragment` once Inventory & Add/Edit SKU is confirmed), **More / Settings** (business profile, Rx desk, payouts, hours, support). |
| **Rider Navigation** | Already organized around 5 tabs (`Home`, `Deliveries`, `Earnings`, `History`, `Profile`), but `RiderDashboardActivity` extends plain `AppCompatActivity` without role/session guard and visually diverges from Customer/Pharmacy. | Convert `RiderDashboardActivity` to `BaseActivity` with `PortalRole.RIDER` guard + clean Light Emerald styling matching the unified marketplace, keeping `Home` (Active Delivery) visually prioritized cleanly when an assignment exists. |
| **Admin & SuperAdmin Tooling** | Both use 4–5 custom dock items (`AdminDashboardActivity`, `SuperAdminDashboardActivity`) backed by demo lists; missing real permission checks (`ADMIN` actions aren't gated by granular permission keys). | Gate every Admin action & tab via `PermissionManager` and bind real backend availability notes transparently (zero fake features if backend lacks an endpoint). |

---

## 3. Preserved Functionality Checklist (Do Not Break)
- Customer: Category filtering, search/sort/filters, medicine details with multi-vendor comparison & pack pricing, vendor-grouped cart calculations & coupon validation, multi-payment checkout flow, simulated Rx upload/review, order lifecycle display & cancellation, saved addresses/wishlist/reviews.
- Pharmacy: Multi-branch order listing, status transitions (`New Order -> Accepted -> Preparing -> Ready for Rider`), inventory adjustments & low-stock alerts, Rx quotation desk.
- Rider: Online/Offline switch, incoming delivery accept/reject, pickup OTP verification (`verifyPickup`), transit (`startTransit`), Google Maps nav intent, Proof of Delivery (`ProofOfDeliveryActivity`) with customer OTP + photo proof + COD collection, earnings & COD remittance (`RiderEarningsFragment`), trip history.
- Shared models (`db/models/*`), `Validator.java`, `CurrencyUtils.java`, and `core/contracts/*`.
