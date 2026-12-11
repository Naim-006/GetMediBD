package com.getmedbd.portals.pharmacy.onboarding;

import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.databinding.ActivityPharmacyOnboardingBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Pharmacy Partner Onboarding & DGDA/PCB KYC Verification Flow.
 */
public class PharmacyOnboardingActivity extends BaseActivity {

    private ActivityPharmacyOnboardingBinding binding;
    private int step = 0; // 0: Welcome/Mode, 1: Business & License, 2: Doc Upload, 3: Verification Status
    private String simStatus = "Pending KYC";
    private boolean dgdaUploaded = false;
    private boolean tradeUploaded = false;
    private boolean pcbUploaded = false;
    private int pickingDocSlot = 0;
    @Nullable private Pharmacy draftPharmacy;
    private final List<StorageContract.UploadedObject> uploadedDocs = new ArrayList<>();

    private final ActivityResultLauncher<String> pickDocLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    uploadRealDoc(uri, pickingDocSlot);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacyOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.pharmacyOnboardingRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnPharmacyOnboardBack);
        binding.btnPharmacyOnboardBack.setOnClickListener(v -> finish());

        render();
    }

    private void render() {
        LinearLayout root = binding.pharmacyOnboardContent;
        root.removeAllViews();

        root.addView(PortalUiHelper.eyebrow(this, "STEP " + (step + 1) + " OF 4 · PARTNER KYC"));
        TextView h = PortalUiHelper.serifTitle(this, "Pharmacy Partner Enrollment", 24f);
        h.setPadding(0, PortalUiHelper.dp(this, 4), 0, PortalUiHelper.dp(this, 10));
        root.addView(h);

        root.addView(PortalUiHelper.filterRow(this,
                Arrays.asList("1. Overview", "2. Details", "3. Docs", "4. Status"),
                stepLabel(),
                selected -> {
                    if (selected.startsWith("1")) step = 0;
                    else if (selected.startsWith("2")) step = 1;
                    else if (selected.startsWith("3")) step = 2;
                    else step = 3;
                    render();
                }));

        if (step == 0) renderWelcome(root);
        else if (step == 1) renderForm(root);
        else if (step == 2) renderDocs(root);
        else renderVerificationStatus(root);
    }

    private String stepLabel() {
        if (step == 0) return "1. Overview";
        if (step == 1) return "2. Details";
        if (step == 2) return "3. Docs";
        return "4. Status";
    }

    private void renderWelcome(@NonNull LinearLayout root) {
        LinearLayout card = PortalUiHelper.glassCard(this, true);
        card.addView(PortalUiHelper.cardTitle(this, "Join GetMediBD Dhaka Pharmacy Network"));
        TextView b = PortalUiHelper.body(this,
                "Reach verified patients across Mirpur, Dhanmondi, Gulshan, Uttara & Banani with 25-minute rider dispatch, digital Rx desk, and cold-chain parcel tracking.",
                true);
        b.setPadding(0, PortalUiHelper.dp(this, 8), 0, 0);
        card.addView(b);
        card.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "New Pharmacy Registration", true, v -> { step = 1; render(); }),
                PortalUiHelper.pillButton(this, "Sign In to Partner Portal", false, v -> {
                    NavigationCoordinator.routeToRoleLogin(this, PortalRole.PHARMACY, false);
                    finish();
                })));
        root.addView(card);
    }

    private void renderForm(@NonNull LinearLayout root) {
        LinearLayout card = PortalUiHelper.glassCard(this, false);
        card.addView(PortalUiHelper.cardTitle(this, "Business, Owner & License Information"));

        CurrentSession onbSess = AuthSessionManager.getInstance(this).getOnboardingOrActiveSession();
        EditText etBiz = new EditText(this);
        etBiz.setHint("Pharmacy Business Name (e.g., GreenCare Pharma)");
        etBiz.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        EditText etOwner = new EditText(this);
        etOwner.setHint("Owner / Managing Director Name");
        if (onbSess != null && !onbSess.getFullName().isEmpty()) etOwner.setText(onbSess.getFullName());
        etOwner.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        EditText etBranch = new EditText(this);
        etBranch.setHint("Branch Area & Address (e.g., Mirpur 10, Dhaka)");
        etBranch.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        EditText etDgda = new EditText(this);
        etDgda.setHint("DGDA Drug License No.");
        etDgda.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        EditText etPcb = new EditText(this);
        etPcb.setHint("Responsible Pharmacist PCB Reg.");
        etPcb.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        card.addView(etBiz);
        card.addView(etOwner);
        card.addView(etBranch);
        card.addView(etDgda);
        card.addView(etPcb);

        card.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Save & Upload Documents", true, v -> {
                    String biz = etBiz.getText().toString().trim();
                    String br = etBranch.getText().toString().trim();
                    String dgda = etDgda.getText().toString().trim();
                    String pcb = etPcb.getText().toString().trim();
                    if (biz.isEmpty() || dgda.isEmpty()) {
                        Toast.makeText(this, "Pharmacy business name and DGDA license are required.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Pharmacy p = new Pharmacy();
                    p.setId("p_" + (System.currentTimeMillis() % 1000000L));
                    p.setName(biz);
                    p.setBranch(br);
                    p.setAddress(br);
                    p.setDgdaLicense(dgda);
                    p.setPharmacistReg(pcb);
                    p.setVerified(false);
                    p.setOpen(false);
                    p.setColdChainCapable(true);
                    draftPharmacy = p;
                    if (!AppRuntimeConfig.isProductionMode()) {
                        DemoEcosystemRepository.getInstance().getPendingPharmacies().add(0, p);
                        DemoEcosystemRepository.getInstance().notifyExternalChange();
                        Toast.makeText(this, "Draft saved.", Toast.LENGTH_SHORT).show();
                    }
                    step = 2;
                    render();
                })));
        root.addView(card);
    }

    private void uploadRealDoc(@NonNull Uri uri, int slot) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.storage(this).uploadPrivateFile(
                    StorageContract.BUCKET_PHARMACY_DOCS,
                    "kyc_slot_" + slot + "_" + System.currentTimeMillis() + ".jpg",
                    uri,
                    res -> {
                        if (res.status == ServiceResult.Status.LOADING) return;
                        if (res.isSuccess() && res.data != null) {
                            uploadedDocs.add(res.data);
                            if (slot == 0) dgdaUploaded = true;
                            else if (slot == 1) tradeUploaded = true;
                            else pcbUploaded = true;
                            Toast.makeText(this, "Document uploaded privately.", Toast.LENGTH_SHORT).show();
                            render();
                        } else {
                            Toast.makeText(this, res.errorMessage != null ? res.errorMessage : "Upload failed.", Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            if (slot == 0) dgdaUploaded = !dgdaUploaded;
            else if (slot == 1) tradeUploaded = !tradeUploaded;
            else pcbUploaded = !pcbUploaded;
            render();
        }
    }

    private void renderDocs(@NonNull LinearLayout root) {
        addDocCard(root, "DGDA Retail Drug License", dgdaUploaded, () -> triggerDocPick(0));
        addDocCard(root, "City Corporation Trade License", tradeUploaded, () -> triggerDocPick(1));
        addDocCard(root, "Grade-A Pharmacist PCB Certificate", pcbUploaded, () -> triggerDocPick(2));

        LinearLayout nav = PortalUiHelper.glassCard(this, false);
        nav.addView(PortalUiHelper.pillButton(this, "Submit Application for Verification", true, v -> {
            if (AppRuntimeConfig.isProductionMode()) {
                CurrentSession sess = AuthSessionManager.getInstance(this).getOnboardingOrActiveSession();
                if (sess == null || sess.isGuest()) {
                    Toast.makeText(this, "Sign in with your Partner account before submitting KYC.", Toast.LENGTH_LONG).show();
                    NavigationCoordinator.routeToRoleLogin(this, PortalRole.PHARMACY, false);
                    return;
                }
                if (draftPharmacy == null || (!dgdaUploaded && uploadedDocs.isEmpty())) {
                    Toast.makeText(this, "Complete Step 2 and attach your DGDA license document.", Toast.LENGTH_LONG).show();
                    return;
                }
                RepositoryProvider.governance(this).submitPharmacyKycApplication(draftPharmacy, uploadedDocs, res -> {
                    if (res.status == ServiceResult.Status.LOADING) return;
                    if (res.isSuccess()) {
                        simStatus = "Pending KYC";
                        step = 3;
                        render();
                    } else {
                        Toast.makeText(this, res.errorMessage != null ? res.errorMessage : "Submission failed.", Toast.LENGTH_LONG).show();
                    }
                });
                return;
            }
            pcbUploaded = true;
            simStatus = "Pending KYC";
            step = 3;
            render();
        }));
        root.addView(nav);
    }

    private void triggerDocPick(int slot) {
        pickingDocSlot = slot;
        if (AppRuntimeConfig.isProductionMode()) {
            pickDocLauncher.launch("*/*");
        } else {
            uploadRealDoc(Uri.EMPTY, slot);
        }
    }

    private void addDocCard(@NonNull LinearLayout root, @NonNull String docName, boolean uploaded, @NonNull Runnable toggle) {
        LinearLayout card = PortalUiHelper.glassCard(this, false);
        card.addView(PortalUiHelper.cardTitle(this, docName));
        TextView badge = PortalUiHelper.statusBadge(this, uploaded ? "Uploaded to Secure Vault" : "Tap Upload to Attach", uploaded ? "accent" : "warn");
        card.addView(badge);
        card.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, uploaded ? "Replace Scan" : "Upload Document", !uploaded, v -> toggle.run())));
        root.addView(card);
    }

    private void renderVerificationStatus(@NonNull LinearLayout root) {
        LinearLayout card = PortalUiHelper.glassCard(this, true);
        card.addView(PortalUiHelper.cardTitle(this, "KYC Verification Status Preview"));
        String tone = "Approved & Active".equals(simStatus) ? "accent" : ("Rejected".equals(simStatus) ? "error" : "warn");
        TextView b = PortalUiHelper.statusBadge(this, simStatus, tone);
        card.addView(b);

        TextView msg = PortalUiHelper.body(this,
                "Approved & Active".equals(simStatus)
                        ? "Your DGDA & PCB documents passed Operations Admin KYC verification. Your branch console is now live."
                        : ("Rejected".equals(simStatus)
                        ? "DGDA license scan blurred. Please re-upload a clear scan in Step 3."
                        : "Admin Compliance Team is verifying your DGDA license and PCB registration."),
                true);
        msg.setPadding(0, PortalUiHelper.dp(this, 8), 0, 0);
        card.addView(msg);

        card.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Refresh Approval Status", true, v -> {
                    AuthSessionManager auth = AuthSessionManager.getInstance(this);
                    if (auth.getOnboardingOrActiveSession() == null) {
                        NavigationCoordinator.routeToRoleLogin(this, PortalRole.PHARMACY, false);
                        finish();
                        return;
                    }
                    auth.refreshActiveSession(PortalRole.PHARMACY, new AuthSessionManager.DetailedAuthCallback() {
                        @Override
                        public void onResolved(com.getmedbd.core.auth.AuthResolution res) {
                            if (res.outcome == com.getmedbd.core.auth.AuthResolution.Outcome.AUTHORIZED) {
                                NavigationCoordinator.routeForResolution(PharmacyOnboardingActivity.this, res);
                            } else {
                                simStatus = res.accountStatus == com.getmedbd.core.session.AccountStatus.REJECTED ? "Rejected" : "Pending KYC";
                                Toast.makeText(PharmacyOnboardingActivity.this,
                                        res.message != null ? res.message : "Still pending Admin review.",
                                        Toast.LENGTH_LONG).show();
                                render();
                            }
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(PharmacyOnboardingActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })));
        root.addView(card);
    }
}
