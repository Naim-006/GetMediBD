<h1 align="center">
  <img src="app/src/main/assets/images/logo.png" width="36" alt="GetMediBD Logo">
  GetMediBD
</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Java_17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Supabase-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white" alt="Supabase" />
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Firebase_FCM-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase FCM" />
</p>

<p align="center">
  <strong>Multi-Vendor Online Pharmacy Marketplace &amp; Delivery Ecosystem</strong>
</p>

<p align="center">
  <em>CSE222 — Object Oriented Programming Lab (Group 2, Section 69_C) · Dept. of CSE, Daffodil International University</em>
</p>

---

## Overview

**GetMediBD** is a native Android (`Java 17`, `165` source files, `57` XML layouts) multi-vendor online pharmacy marketplace built on **Supabase** (GoTrue Auth, PostgreSQL with Row-Level Security, Atomic RPCs, Private Storage, and Realtime WebSockets) with **Firebase Cloud Messaging (FCM)** and **English/Bangla (`values-bn`)** localization.

The platform connects **five role-isolated portals** inside a single application:

| Portal | Entry Activity | Core Responsibilities |
| --- | --- | --- |
| **Customer** | `SplashActivity` → `WelcomeActivity` → `MainActivity` | Guest browsing, generic/brand search, price comparison & sorting, multi-vendor cart & checkout (`checkout_cart_multi_vendor`), private prescription upload & Gemini OCR (`GeminiOcrService`), order tracking & delivery OTP |
| **Pharmacy** | `PharmacyDashboardActivity` / `PharmacyOnboardingActivity` | DGDA KYC onboarding, atomic inventory adjustment (`adjust_pharmacy_stock_atomic`), SKU management, order fulfillment, prescription review & quoting |
| **Rider** | `RiderDashboardActivity` / `RiderOnboardingActivity` | KYC onboarding, atomic delivery claim (`claim_delivery_atomic`), foreground GPS tracking (`RiderLocationService`), Google Maps Intent navigation, OTP + photo proof completion (`complete_delivery_atomic`) |
| **Admin** | `AdminDashboardActivity` | Atomic Pharmacy & Rider KYC review (`review_partner_kyc`), order & prescription compliance monitoring, disputes, payments, and analytics |
| **Super Admin** | `SuperAdminDashboardActivity` | Admin RBAC permissions (`admin_permissions`), platform fees & feature flags (`platform_settings`), security controls, and `auth_audit_events` trail |

---

## Architecture

```text
  5 Role-Based Portals (Customer · Pharmacy · Rider · Admin · SuperAdmin)
                                    │
                                    ▼
       Core Layer (BaseActivity · NavigationCoordinator · AuthSessionManager
                   EncryptedSessionStore [AES-256-GCM] · 9 Contracts)
                                    │
                                    ▼
      Data & Sync (RepositoryProvider · 8 Supabase*Repositories · Retrofit 2.9.0
                   SupabaseRealtimeClient [Phoenix WS] · DemoEcosystemRepository)
                                    │
                                    ▼
    Supabase Backend (GoTrue Auth · PostgreSQL + RLS + RPCs · Private Storage)
```

---

## Technology Stack (Verified from `build.gradle` & `app/build.gradle`)

| Layer | Technology & Version |
| --- | --- |
| Language & Build | Java `17`, Gradle `8.4`, Android Gradle Plugin `8.3.2`, Kotlin Gradle Plugin `1.9.0` |
| Android SDK | `minSdk 24`, `targetSdk 34`, `compileSdk 34`, `ViewBinding` & `BuildConfig` enabled |
| Networking & JSON | Retrofit `2.9.0`, Gson Converter `2.9.0`, Gson `2.10.1`, OkHttp (REST + Phoenix WebSocket) |
| Backend & Auth | Supabase (GoTrue Auth, PostgreSQL + RLS + RPCs, Private Storage, Realtime) |
| Notifications | Firebase Cloud Messaging (`firebase-messaging:24.1.2`) via `GetMediFcmService` |
| AI / OCR | Google Gemini Vision API (`GeminiOcrService` in `adb/ai/`) |
| UI & Media | Material `1.10.0`, Glide `4.16.0`, BlurView `2.0.5`, Lottie `6.3.0`, DynamicAnimation `1.0.0` |
| Testing | JUnit `4.13.2`, AndroidX Test JUnit `1.1.5`, Espresso `3.5.1` |

---

## Project Structure

```text
app/src/main/
├── java/com/getmedbd/
│   ├── adb/
│   │   ├── ai/                  # GeminiOcrService
│   │   └── auth/                # Login, Register, VerifyEmail, MFA, AccountStatus, AuthCallback
│   ├── core/
│   │   ├── auth/                # AuthSessionManager, EncryptedSessionStore (AES-256-GCM), SupabaseAuthHelper
│   │   ├── common/              # BaseActivity (role gate & edge-to-edge)
│   │   ├── contracts/           # 9 service/repository interfaces + ServiceResult + AppRuntimeConfig
│   │   ├── errors/              # ErrorMapper
│   │   ├── navigation/          # NavigationCoordinator
│   │   ├── notifications/       # GetMediFcmService, NotificationChannels, PushRouter, PushTokens
│   │   ├── permissions/         # PermissionManager
│   │   ├── session/             # CurrentSession, PortalRole, AccountStatus, RoleMembership
│   │   ├── theme/               # ThemeManager, LocaleManager (EN/BN)
│   │   └── validation/          # Validator (email & Bangladesh +880 E.164 phone)
│   ├── db/
│   │   ├── demo/                # DemoEcosystemRepository & DemoModels (offline fallback)
│   │   ├── local/               # LocalDatabase
│   │   ├── models/              # Domain POJOs (User, Pharmacy, Medicine, Order, Delivery, Rider)
│   │   └── remote/
│   │       ├── repository/      # RepositoryProvider + 8 Supabase*Repository implementations
│   │       └── supabase/        # SupabaseDataApi, SupabaseLiveSync, SupabaseRealtimeClient, supabase.sql.txt
│   ├── portals/
│   │   ├── customer/            # 12 subpackages
│   │   ├── pharmacy/            # 9 subpackages
│   │   ├── rider/               # 10 subpackages (incl. RiderLocationService)
│   │   ├── admin/               # 9 subpackages
│   │   └── superintendent/      # 6 subpackages (SuperAdmin)
│   └── ui/components/           # GlassCardView, BlurView helpers, OrderTimelineView, PortalSectionHostFragment
└── res/
    ├── values/                  # Default English strings, colors, themes
    └── values-bn/               # Bangla localization (strings.xml)
```

---

## Setup & Configuration

1. **Clone the repository:**
   ```bash
   git clone https://github.com/Naim-006/GetMediBD.git
   cd GetMediBD
   ```
2. **Configure `local.properties` (git-ignored — never commit secrets):**
   ```properties
   sdk.dir=/path/to/Android/Sdk
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-publishable-anon-key
   GEMINI_API_KEY=your-gemini-api-key
   ```
   *(If `SUPABASE_URL` / `SUPABASE_ANON_KEY` are omitted, `AppRuntimeConfig` runs the app in isolated Demo Mode via `DemoEcosystemRepository`.)*
3. **Add Firebase configuration:**
   Place your `google-services.json` inside `app/` (`app/google-services.json`, git-ignored) for Firebase Cloud Messaging.
4. **Apply Supabase SQL Schema:**
   Run `app/src/main/java/com/getmedbd/db/remote/supabase/supabase.sql.txt` in your Supabase SQL Editor to create tables, RLS policies, triggers, storage buckets, and atomic RPCs.

---

## Team

| Member | Student ID | Role / Portal Ownership | Branch |
| --- | --- | --- | --- |
| Naim Hossain | 252-15-178 | Team Leader, Database, Pharmacy Portal | `Branch--Naim` |
| Ajmine Adil | 252-15-172 | Customer Portal, Auth & Core Services | `Branch--Ajmine` |
| Rezuan Hassan | 252-15-045 | Admin Portal, Database | `Branch--Rezuan` |
| Jhuma | 252-15-713 | Rider & Delivery Portal | `Branch--Jhuma` |
| Asha | 252-15-179 | Super Admin Portal | `Branch--Asha` |

---

## Current Status & Known Limitations

- **Live Backend:** Supabase Auth, role resolution (`get_my_access_context`), catalog discovery, multi-vendor checkout RPC, private Storage uploads, atomic rider claim/completion RPCs, Realtime WebSockets, and FCM token registration are implemented.
- **Partial Integrations:** Digital payment gateways (bKash/Nagad/SSLCommerz) create tracked `initiated` payment sessions awaiting an external webhook; `checkout_cart_multi_vendor` does not yet decrement `medicines.stock` with `FOR UPDATE`; turn-by-turn navigation delegates to the external Google Maps app via `Intent`.
