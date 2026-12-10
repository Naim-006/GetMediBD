# GetMediBD — Frontend Architecture Documentation

**Stack:** Native Android (Java 17 + XML), ViewBinding, Material 3 Components, RecyclerView, ConstraintLayout, Fragments & Activities  
**Design Identity:** Dark Botanical Glass (default) & Editorial Sage Light (`ThemeManager`)  
**Currency:** Bangladeshi Taka (`৳`)

---

## 1. Package Structure

```text
com.getmedbd
├── GetMedBDApplication.java         # Initializes ThemeManager & shared app config
├── adb.auth.*                       # Login, Register, OTP Verification, Forgot/Reset Password
├── adb.ai.*                         # Existing OCR/AI service contracts (backend deferred)
├── adb.map.*                        # Existing Map/Location service stubs (backend deferred)
├── adb.notification.*               # Existing FCM/Realtime stubs (backend deferred)
├── adb.payment.*                    # Existing Payment/Checkout stubs (backend deferred)
├── core
│   ├── common/                      # BaseActivity (edge-to-edge), BasePlaceholderActivity
│   ├── constants/                   # AppConstants
│   ├── contracts/                   # AuthContract, CatalogContract, OrderContract, PrescriptionContract, DeliveryContract, GovernanceContract
│   ├── dev/                         # PortalSelectorActivity (Demo 5-Portal Role Switcher)
│   ├── navigation/                  # NavGraph, PortalRouter
│   ├── theme/                       # ThemeManager (Dark Botanical Glass <-> Editorial Sage Light)
│   └── utils/                       # CurrencyUtils, StringUtils, DateUtils
├── db
│   ├── demo/                        # DemoEcosystemRepository (centralized reactive 5-portal demo state)
│   └── models/                      # Medicine, Pharmacy, Order, User, Rider, Delivery, DemoModels
├── ui.components/                   # Shared Design System & Reusable Views
│   ├── AmbientBokehView             # Botanical emerald radial ambient orbs
│   ├── GlassCardView                # Specular frosted surface container
│   ├── GlassMotionHelper            # SpringAnimation press, levitation, BlurView setup, insets
│   ├── FloatingGlassBottomNav       # 5-tab floating translucent dock
│   ├── Pharmaceutical3DStageView    # Native multi-angle interactive 3D studio stage (no WebView)
│   ├── Product3DSnapshotCache       # Studio-lit transparent 3D product Bitmap generator & cache
│   ├── ProductBentoCard             # Asymmetric bento product card
│   ├── VendorCompareRow             # Multi-vendor pharmacy comparison row
│   ├── QuantityStepperPill          # Tactile - 01 + stepper
│   ├── OrderTimelineView            # Vertical animated delivery lifecycle timeline
│   ├── FrostedEmptyState            # Reusable empty/error state with CTA
│   ├── PortalUiHelper               # Shared frosted UI builder for Pharmacy, Admin & SuperAdmin consoles
│   └── GlassSkeletonLoader          # Shimmering glass skeleton loader
└── portals
    ├── customer.*                   # Customer Portal (Ajmine)
    ├── pharmacy.*                   # Pharmacy Partner Portal (Naim)
    ├── rider.*                      # Rider & Delivery Portal (Jhuma)
    ├── admin.*                      # Operations Admin Portal (Rezuan)
    └── superintendent.*             # SuperAdmin Portal (Asha)
```

---

## 2. Centralized Demo State & Cross-Portal Flow

`DemoEcosystemRepository` (`com.getmedbd.db.demo.DemoEcosystemRepository`) serves as the single reactive in-memory state store across all five portals during the frontend phase:

- **Customer → Pharmacy → Rider → Customer:**
  - Customer adds vendor-specific items to the multi-vendor cart, applies `MEDI10` / `WELCOME50`, selects a Dhaka address and payment UI (`bKash`, `Nagad`, `Card`, `COD`), and places an order.
  - Order immediately appears in **Customer Orders**, **Pharmacy Orders**, **Admin Orders**, and **SuperAdmin Audit Logs**.
  - Pharmacy accepts, packs, and marks the order `Ready for Rider`, pushing a `Delivery` request into **RiderRepository** (`Jhuma`).
  - Rider accepts, verifies Pickup OTP, transits, and completes Delivery OTP + Proof of Delivery -> Customer order updates to `Delivered`, and Pharmacy/Admin/SuperAdmin totals update automatically.
- **Prescription Simulation:**
  - Customer simulates Rx capture/upload -> simulated OCR review -> submits to Pharmacist Rx Desk -> Pharmacy reviews, adjusts or suggests alternatives, sends quote -> Customer views quote and adds to Cart.
- **Governance & Settings:**
  - Admin approves/suspends pharmacies or riders and resolves disputes/support tickets -> reflected live in Customer discovery & Pharmacy status.
  - SuperAdmin adjusts commission %, express fee (`৳`), cold-chain surcharge (`৳`), RBAC permissions, or feature flags -> reflected live across Cart, Checkout, and Pharmacy Settlements.

---

## 3. Future Backend Integration Points

All demo data flows sit behind `DemoEcosystemRepository` and `com.getmedbd.core.contracts.*`. Replacing demo data with **Supabase**, **Firebase Auth/FCM**, **Tesseract/Vision AI OCR**, **SSLCommerz/bKash/Nagad**, and **Google Maps/GPS** requires implementing the contract interfaces without rewriting the UI screens.
