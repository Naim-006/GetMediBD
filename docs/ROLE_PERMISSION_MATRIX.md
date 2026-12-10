# GetMediBD — Role & Permission Matrix

**Authoritative Source:** Backend user profile / JWT claims (`user_roles`, `account_status`, `permissions[]`). Client UI checks enforce route hygiene only; database RLS and Edge Functions / RPCs enforce security.

---

## 1. Role Definitions & Account Statuses
| Role Code | Portal | Scope Boundary | Valid Statuses |
| :--- | :--- | :--- | :--- |
| `GUEST` | Customer (Public Subset) | Browse public catalog, search, compare pharmacies, manage local pre-auth cart | Ephemeral local |
| `CUSTOMER` | Customer Portal | Own cart, own orders, own prescriptions, own saved addresses, reviews | `ACTIVE`, `RESTRICTED`, `SUSPENDED` |
| `PHARMACY` | Pharmacy Portal | Only `pharmacy_id` owned/assigned to authenticated partner | `PENDING_KYC`, `ACTIVE`, `SUSPENDED`, `REJECTED` |
| `RIDER` | Rider Portal | Only assigned deliveries (`rider_id = uid`) + eligible zone offers | `PENDING_KYC`, `ACTIVE`, `SUSPENDED`, `REJECTED` |
| `ADMIN` | Admin Portal | Marketplace ops scoped by granted `permissions[]` | `ACTIVE`, `DEACTIVATED` |
| `SUPER_ADMIN` | SuperAdmin Portal | Full platform configuration, RBAC provisioning, finance & security audit | `ACTIVE`, `DEACTIVATED` |

*Suspended/Deactivated Policy:* Any account with status `SUSPENDED` / `DEACTIVATED` / `REJECTED` is blocked upon login and session refresh, displays an explicit status notice screen, and cannot access protected routes.

---

## 2. Cross-Portal Screen & Action Access Matrix

| Capability / Screen | Guest | Customer | Pharmacy | Rider | Admin | Super Admin |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Welcome & Role Entry | Yes | Auto-redirect | Auto-redirect | Auto-redirect | Auto-redirect | Auto-redirect |
| Browse Medicines / Pharmacies / Storefronts | Yes | Yes | No (Portal Isolated) | No | Read via Ops | Read via Governance |
| Cart (Local Browse Pre-Auth) | Yes | Yes | No | No | No | No |
| Checkout, Place Order & Pay | Redirect to Customer Auth | Own Only | No | No | No | No |
| Upload Prescription & View History | Redirect to Customer Auth | Own Only | Own Pharmacy Rx Only | No | Audit Only (Perm) | Audit Only |
| Accept / Prepare / Ready Pharmacy Orders | No | No | Own Branch Only | No | Reassign Only (Perm) | No |
| Manage Branch Inventory & Pricing | No | No | Own Branch Only | No | Master Catalog Review | Marketplace Config |
| Accept / Pick Up / Deliver Orders | No | No | No | Assigned / Eligible Only | Override Assign (Perm) | No |
| Approve / Suspend Pharmacy or Rider KYC | No | No | No | No | Yes (`ADMIN_KYC`) | Yes |
| Resolve Disputes & Issue Refunds | No | Open Request Only | View Branch Disputes | Report Delivery Issue | Yes (`ADMIN_REFUND`) | Yes |
| Create / Deactivate Admin & Edit RBAC | No | No | No | No | No | **Yes (Exclusive)** |
| Modify Commission %, Delivery Fees, Maintenance Flag | No | No | No | No | No | **Yes (Exclusive)** |
| View Immutable Audit Logs | No | No | No | No | Filtered Ops Only | **Yes (Full Trail)** |
