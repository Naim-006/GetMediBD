# GetMediBD — Shared Android Foundation & 5-Portal Architecture

**Baseline Branch:** `main`  
**Language & UI Stack:** Native Android Java (JDK 17) + XML (`ViewBinding`, `ConstraintLayout`, `Material3`, `WindowCompat`, `BlurView`, `DynamicAnimation`, `Lottie`, offline Three.js WebGL bridge)  
**Currency:** Bangladeshi Taka (`৳`)

---

## 1. Team Ownership Boundaries

Each developer works inside their assigned portal package and implements features against the shared contracts in `com.getmedbd.core.contracts.*` and models in `com.getmedbd.db.models.*`.

| Developer | Assigned Ownership | Primary Packages |
| :--- | :--- | :--- |
| **Naim** | Shared architecture, design system, **Pharmacy Portal**, integration coordination | `com.getmedbd.core.*`, `com.getmedbd.ui.components.*`, `com.getmedbd.portals.pharmacy.*` |
| **Ajmine** | **Customer Portal** | `com.getmedbd.portals.customer.*` |
| **Rezuan** | Database & **Admin Portal** | `com.getmedbd.db.*`, `com.getmedbd.portals.admin.*` |
| **Jhuma** | **Rider Portal** (existing implementation preserved) | `com.getmedbd.portals.rider.*` |
| **Asha** | **SuperAdmin Portal** | `com.getmedbd.portals.superintendent.*` |

---

## 2. Dual Luxury Design System

Runtime theme switching is managed by `com.getmedbd.core.theme.ThemeManager` (initialized in `GetMedBDApplication`):
- **Dark Botanical Glass** (`res/values-night/colors.xml`, `res/values-night/themes.xml` — default): `#04140F → #071D16` canvas, `#14FFFFFF` / `#1FFFFFFF` glass over `BlurView`, `1dp` top-left specular stroke (`#33FFFFFF → #0AFFFFFF`), `#0D6E52` / `#138A67` emerald accent, `#A8C9A5` soft sage, `#F3F7F4` / `#9AB0A6` typography.
- **Editorial Sage Light** (`res/values/colors.xml`, `res/values/themes.xml`): `#EDF2EE` alabaster-mint canvas, `#81987D` hero 3D backdrop, `#FFFFFF` / `#CCFFFFFF` ceramic glass, `#1F4D3A` forest green accent, `#13231D` / `#65786F` typography.
- **Typography (`res/font/`):** `Cormorant Garamond` (`cormorant_garamond.xml`) for editorial headings + `Plus Jakarta Sans` (`plus_jakarta_sans.xml`) for UI labels, tabular `৳` pricing, and badges.

---

## 3. Reusable UI Component Library (`com.getmedbd.ui.components.*`)

| Component | Purpose |
| :--- | :--- |
| `GlassMotionHelper` | `SpringAnimation` (`0.96f` press bounce + haptics), badge pop, levitation `ObjectAnimator`, `BlurView` (`RenderEffectBlur` API 31+ / `RenderScriptBlur` fallback), and `WindowCompat` inset helpers |
| `AmbientBokehView` | Organic drifting botanical emerald bokeh orbs behind frosted surfaces |
| `GlassCardView` | Specular frosted container with outline clipping and optional `BlurView` attachment |
| `FloatingGlassBottomNav` | 5-tab floating translucent glass pill navigation dock |
| `Pharmaceutical3DStageView` | Interactive offline Three.js WebGL studio stage (`assets/3d/studio.html` + `three.min.js`) with drag spin, 4 camera presets, gyroscope tilt, and instant studio bitmap fallback |
| `Product3DSnapshotCache` | Offscreen high-FPS studio-lit 3D transparent `Bitmap` cache (`vial`, `jar`, `blister`, `dropper`, `inhaler`) for 60fps `RecyclerView` feeds |
| `ProductBentoCard` | Reusable Bento product card (`view_product_bento_card.xml`) |
| `VendorCompareRow` | Reusable Pharmacy price/ETA selector row (`view_vendor_compare_row.xml`) |
| `QuantityStepperPill` | Tactile `- 01 +` stepper (`view_quantity_stepper.xml`) |
| `OrderTimelineView` | Animated vertical delivery stage progress view |
| `FrostedEmptyState` | Frosted empty state with CTA pill (`view_frosted_empty_state.xml`) |
| `GlassSkeletonLoader` | Pulsing frosted skeleton loader (`view_glass_skeleton.xml`) |
| `PortalPlaceholderFragment` | Shared placeholder destination fragment (`fragment_portal_placeholder.xml`) |

---

## 4. Shared Navigation, Dev Selector & Service Contracts

- **Navigation:** `com.getmedbd.core.navigation.NavGraph`, `com.getmedbd.core.navigation.PortalRouter`, and `res/navigation/nav_graph.xml`.
- **Dev-Only Portal Selector:** `com.getmedbd.core.dev.PortalSelectorActivity` (gated by `BuildConfig.DEBUG`) launched from `LoginActivity` (`DEV: 5 Portals ▾`) or portal headers (`Portals ▾`) to test any of the 5 portals independently.
- **Service Contracts (`com.getmedbd.core.contracts.*`):** `AuthContract`, `CatalogContract`, `OrderContract`, `PrescriptionContract`, `DeliveryContract`, `GovernanceContract`.

---

## 5. Five Portal Foundations Created / Preserved

1. **Customer Portal (`Ajmine`):** `MainActivity` (`FloatingGlassBottomNav`), `HomeFragment` (3D stage preview + destination links), `MedicinesFragment`, `PharmaciesFragment`, `PrescriptionFragment`, `CartFragment`, `OrdersFragment`, `ProfileFragment`, `WishlistFragment`, `ReviewsFragment`, `CheckoutActivity`, `AddressActivity`, plus `SplashActivity` & `WelcomeActivity` 3D onboarding showcase.
2. **Pharmacy Portal (`Naim`):** `PharmacyDashboardActivity` + `PharmacyOrdersFragment`, `InventoryFragment`, `PharmacyMedicinesFragment`, `PharmacyPrescriptionsFragment`, `EarningsFragment`, `PharmacyReviewsFragment`, `PharmacyProfileActivity`.
3. **Rider Portal (`Jhuma`):** Existing `RiderDashboardActivity`, `RiderRepository`, `ActiveDeliveriesFragment`, `RiderOrdersFragment`, `RiderEarningsFragment`, `DeliveryHistoryFragment`, `ProofOfDeliveryActivity`, `RiderProfileActivity`, and `RiderLocationService` preserved intact.
4. **Admin Portal (`Rezuan`):** `AdminDashboardActivity` + `AdminOrdersFragment`, `AdminPharmaciesFragment`, `AdminPrescriptionsFragment`, `UsersFragment`, `AdminMedicinesFragment`, `PaymentsFragment`, `ComplaintsFragment`, `ReportsFragment`.
5. **SuperAdmin Portal (`Asha`):** `SuperAdminDashboardActivity` + `AdminsFragment`, `PermissionsFragment`, `SecurityFragment`, `AuditFragment`, `SettingsFragment`.

---

## 6. Build-Blocking Fixes Applied to Baseline Repository

1. Removed redundant `allprojects { repositories { ... } }` from root `build.gradle` (which conflicted with `FAIL_ON_PROJECT_REPOS` in `settings.gradle`) and updated Android Gradle Plugin from `8.1.0` to `8.3.2` for JBR 21 (`JdkImageTransform`) and `compileSdk 34` compatibility.
2. Created missing `GetMedBDApplication.java` declared in `AndroidManifest.xml`.
3. Removed invalid nested `res/drawable/backgrounds/card_background.xml` directory that conflicted with AAPT2.
4. Added `mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml` adaptive launcher icons referenced by `AndroidManifest.xml`.
5. Replaced private `@android:drawable/ic_menu_*` icon references in `res/menu/bottom_nav_menu.xml` with app vector drawables.
6. Fixed broken `com.getmedbd.data.models.*` imports in `MedicineMatcher.java` and `PrescriptionProcessor.java` to `com.getmedbd.db.models.*`.
7. Fixed `res/navigation/nav_graph.xml` fragment class paths from `com.getmedbd.customer.*` to `com.getmedbd.portals.customer.*`.
