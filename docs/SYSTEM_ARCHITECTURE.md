# GetMediBD — Phase 1 Target System Architecture & Isolation Plan

**Target Stack:** Native Android (**Java 17 + XML**), ViewBinding, Material 3 Components, Retrofit 2 / OkHttp (or Supabase REST/Auth/Storage Java clients), PostgreSQL + Row Level Security (Supabase).

---

## 1. Proposed Modular Architecture (Progressive Refactor from Current Packages)

Rather than a disruptive big-bang move that breaks existing imports, packages align incrementally toward clear separation of concerns:

```text
com.getmedbd
├── core
│   ├── auth/          # AuthSessionManager (JWT, refresh, sign-out cleanup, guest-to-user merge)
│   ├── session/       # CurrentSession state holder (userId, serverRole, accountStatus, scopedVendorId)
│   ├── permissions/   # PermissionManager (portal guard + granular action permissions)
│   ├── navigation/    # NavigationCoordinator (server-authoritative portal router & deep-link guard)
│   ├── errors/        # Unified ErrorMapper (auth, permission, network, validation, backend)
│   ├── common/        # BaseActivity (enforces role guard before inflation + clean inset handling)
│   ├── theme/         # ThemeManager (Clean Light Mode default; optional Dark Botanical toggle)
│   └── contracts/     # Repository & Service Interfaces (Auth, Catalog, Order, Rx, Delivery, Governance)
├── data
│   ├── models/        # Shared domain entities (preserve db/models/* without breaking serialization)
│   ├── remote/        # Retrofit/Supabase REST clients, Storage uploader, FCM/Realtime bridges
│   ├── local/         # SQLite cache / encrypted session token storage (EncryptedSharedPreferences)
│   └── repositories/  # Domain repositories (CatalogRepository, OrderRepository, PharmacyRepository,
│                      # RiderRepository, AdminRepository, GovernanceRepository + Demo fallback mode)
└── features (preserving portals/* packages for clean team continuity)
    ├── welcome/       # WelcomeRoleActivity (4 visible cards + hidden 5-tap Admin/SuperAdmin drawer)
    ├── customer/      # Auth + Home, Categories, Rx, Orders, Profile (Guest-aware)
    ├── pharmacy/      # Role-isolated Pharmacy Login -> Dashboard, Orders, Inventory, More/Settings
    ├── rider/         # Role-isolated Rider Login -> Home, Deliveries, Earnings, History, Profile
    ├── admin/         # Role-isolated Admin Login -> Overview, Orders, Pharmacies, Riders, Customers, Reports, Support
    └── superintendent/# Role-isolated SuperAdmin Login -> Overview, Users & Roles, Marketplace, Transactions, Finance, Analytics, System, Audit
```

---

## 2. Application Entry & Hidden Administrative Access Flow

```mermaid
flowchart TD
    Launch[App Launch: SplashActivity] --> SessionCheck{Valid Session Token?}
    SessionCheck -->|Yes| ResolveRole[Fetch Server Authoritative Role & Account Status]
    SessionCheck -->|No| Welcome[Welcome Screen: 4 Visible Cards]

    Welcome -->|Card 1| CustLogin[Customer Login / Sign Up / Forgot Password]
    Welcome -->|Card 2| GuestMode[Explore as Guest -> Public Customer Portal]
    Welcome -->|Card 3| PharmLogin[Pharmacy Partner Login]
    Welcome -->|Card 4| RiderLogin[Rider Partner Login]

    Welcome -->|5 Consecutive Taps on Brand Emblem| HiddenPanel[Reveal Hidden Admin Access Panel]
    HiddenPanel --> AdminLogin[Admin Operations Login]
    HiddenPanel --> SuperLogin[Super Admin Governance Login]

    CustLogin & PharmLogin & RiderLogin & AdminLogin & SuperLogin --> BackendAuth[Authenticate Credentials + Resolve Server Role & Status]
    BackendAuth -->|Suspended / Disabled| Rejected[Show Account Suspended Dialog & Sign Out]
    BackendAuth -->|Role Mismatch vs Portal| Mismatch[Deny Portal Entry & Prompt Authorized Portal / Logout]
    BackendAuth -->|Role == CUSTOMER| P_Cust[Customer Portal]
    BackendAuth -->|Role == PHARMACY| P_Pharm[Pharmacy Portal]
    BackendAuth -->|Role == RIDER| P_Rider[Rider Portal]
    BackendAuth -->|Role == ADMIN| P_Admin[Admin Portal]
    BackendAuth -->|Role == SUPER_ADMIN| P_Super[SuperAdmin Portal]
```

---

## 3. Portal & Data Isolation Architecture (Defense in Depth)

1. **Client UI Entry Isolation:**
   - Remove `PortalSelectorActivity` and `"Portals ▾"` switcher pills from production (`BuildConfig.DEBUG` debug tools never bypass `SessionManager` in release).
   - Separate dedicated login entry context (`EXTRA_EXPECTED_ROLE`) per card (`Customer`, `Pharmacy`, `Rider`, `Admin`, `SuperAdmin`) while **never trusting `EXTRA_EXPECTED_ROLE` as proof of authorization** — only the backend-returned profile/JWT claim determines portal routing.
2. **Activity / Deep-Link Route Guard (`BaseActivity` + `NavigationCoordinator`):**
   - Every protected Activity overrides `protected PortalRole requiredPortalRole()` (or permission key).
   - `BaseActivity.onCreate()` verifies `SessionManager.isAuthorizedFor(requiredPortalRole())` **before rendering sensitive views**; unauthorized deep links or stale intents immediately `finish()` cleanly and redirect to Welcome/Login or Authorized Portal.
   - Guest users trying protected Customer flows (`CheckoutActivity`, `OrdersFragment` personal history, `PrescriptionFragment` submission, `AddressActivity`, `Profile` edits) hit a **Guest-to-Customer Auth Gate** that preserves active guest cart items across sign-in.
3. **Session & Account Switching Hygiene:**
   - `AuthSessionManager.signOut()` clears: auth tokens, in-memory repositories/caches, active cart/drafts (unless merging intentional guest cart), FCM user topic subscriptions, and Activity back stack (`FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`).
4. **Server-Side Data Isolation (Supabase PostgreSQL RLS):**
   - Customers query only `orders.customer_id = auth.uid()` and public `medicines`/`pharmacies`.
   - Pharmacies query only records scoped to `pharmacy_id IN (user_managed_pharmacies)` (`orders`, `inventory`, `prescriptions`).
   - Riders query only assigned `deliveries.rider_id = auth.uid()` or zone-eligible pickup offers.
   - Admins only read/act within delegated `role_permissions`.
   - SuperAdmin service/commission mutations require server verification + audit trigger row (`audit_logs`).
   - Android APK stores only public `SUPABASE_URL` & `SUPABASE_ANON_KEY`; **never** embed `service_role` keys.

---

## 4. Clean Light-First Design System Token Strategy
- **Default Theme:** Clean Light-themed clinical healthcare aesthetic (`ThemeManager` defaults to `LIGHT`, while keeping subtle Dark mode toggle only as an accessible user preference if desired):
  - Canvas Background: Soft neutral off-white `#F7F9F8` / `#F2F6F4`
  - Elevated Card Surface: Pure White `#FFFFFF` with restrained `1dp` `#DCE5DF` border and subtle `1dp–2dp` elevation
  - Primary Brand Color: Emerald Green `#116A4B`
  - Secondary / Supporting Sage: `#E8F1EC` / `#6F8B7D`
  - Primary Ink: Deep Charcoal `#12201B` | Secondary Ink: `#5A6B63`
  - Typography: `Plus Jakarta Sans` clean UI scale (`24sp` screen heading, `18sp` section heading, `14sp` body, `12sp` supporting/labels, `14sp–18sp` bold tabular `tnum` numerals); restrained serif (`Cormorant Garamond`) reserved selectively or unified under `Plus Jakarta Sans` for crisp medical legibility.
  - Spacing Scale: Strict `4dp / 8dp / 12dp / 16dp / 20dp / 24dp` grid; minimum `48dp` touch targets; zero excessive glassmorphism, stacked bokeh gradients, or floating clutter.
