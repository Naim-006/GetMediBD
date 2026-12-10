# GetMediBD — Core Cross-Portal User Journeys

All five portals share reactive demo state via `DemoEcosystemRepository` + `RiderRepository`, allowing an order or KYC change in one portal to update downstream screens immediately.

---

## 1. Customer Purchase & Delivery Journey
```mermaid
flowchart LR
    A[Home Dashboard] --> B[Explore Search / Categories]
    B --> C[Medicine Details: Overview / Compare / Clinical Info]
    C --> D[Select Pharmacy Offer & Pack]
    D --> E[Cart Bottom Sheet / Coupon MEDI10]
    E --> F[Checkout: Dhaka Address + bKash/Nagad/Card/COD]
    F --> G[Order Success / Pending / Failure Sim]
    G --> H[Order Details & Live Timeline]
```

## 2. Prescription Assistance & Quotation Flow
```mermaid
flowchart LR
    A[Rx Scan Tab] --> B[Capture / Gallery Sim]
    B --> C[Processing Beam Animation]
    C --> D[Extracted Medicine Checklist]
    D --> E[Select Verified Pharmacy]
    E --> F[Submit Prescription #RX]
    F --> G[Pharmacy Business > Rx Desk Review]
    G --> H[Pharmacist Sends Quote / Verify]
    H --> I[Customer Prescription Details -> Add to Cart]
```

## 3. Pharmacy Order Fulfillment Flow
```mermaid
flowchart LR
    A[Pharmacy Dashboard] --> B[Orders Queue]
    B --> C[Pharmacy Order Detail]
    C -->|Accept Order| D[Accepted]
    D -->|Prepare| E[Preparing]
    E -->|Ready for Rider| F[Pushed to RiderRepository Queue]
    C -->|Reject| G[Rejection Reason Saved]
```

## 4. Rider Delivery Lifecycle
```mermaid
flowchart LR
    A[Rider Home: Active / Idle] -->|If Idle| B[Deliveries Tab: Requests]
    B -->|Accept Delivery| C[Home Prioritized: Assigned]
    C -->|Enter Pickup OTP| D[Picked Up -> Sync Customer Order]
    D -->|Start Transit| E[In Transit]
    E -->|Customer Arrived| F[Proof of Delivery: OTP + Photo + COD Confirm]
    F -->|Complete| G[Delivered + Earnings & History Updated]
    C -->|Issue / Unreachable| H[Return to Pharmacy Flow]
```

## 5. Admin Pharmacy KYC Governance
```mermaid
flowchart LR
    A[Admin Overview: Pending KYC Alert] --> B[Directory > Pharmacies KYC]
    B --> C[Review DGDA & PCB Documents]
    C -->|Confirm Approve| D[Verified Active -> Visible in Customer Portal]
    C -->|Confirm Reject| E[Removed from Pending Queue]
    D -->|Suspend / Reinstate| F[Updated Live Store Availability]
```

## 6. SuperAdmin Platform Configuration Flow
```mermaid
flowchart LR
    A[SuperAdmin Overview] --> B[Access: Create/Deactivate Admin or Edit RBAC]
    A --> C[Finance: Commission % / Express Fee ৳ + Confirmation]
    C --> D[Auto-Recalculated in Customer Checkout & Pharmacy Earnings]
    A --> E[System: Maintenance Mode Flag + Confirmation]
    E --> F[Live Maintenance Banner on Customer MainActivity]
    B & C & E --> G[Logged in Immutable Cross-Portal Audit Trail]
```
