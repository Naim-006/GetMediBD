package com.getmedbd.portals.rider.onboarding;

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
import com.getmedbd.databinding.ActivityRiderOnboardingBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Rider Partner Onboarding Flow: Personal & Vehicle Details,
 * Real NID/Driving License Uploads to Private Storage, and Admin Approval Gate.
 */
public class RiderOnboardingActivity extends BaseActivity {

    private ActivityRiderOnboardingBinding binding;
    private int step = 0;
    private String kycState = "Pending KYC";
    private boolean nidDoc = false;
    private boolean licenseDoc = false;
    private int pickingSlot = 0;
    @Nullable private DemoModels.RiderApplicant draftApplicant;
    private final List<StorageContract.UploadedObject> uploadedDocs = new ArrayList<>();

    private final ActivityResultLauncher<String> pickDocLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    uploadDoc(uri, pickingSlot);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRiderOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.riderOnboardingRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnRiderOnboardBack);
        binding.btnRiderOnboardBack.setOnClickListener(v -> finish());
        render();
    }

    private void render() {
        LinearLayout root = binding.riderOnboardContent;
        root.removeAllViews();

        root.addView(PortalUiHelper.eyebrow(this, "STEP " + (step + 1) + " OF 4 · FLEET KYC"));
        TextView h = PortalUiHelper.serifTitle(this, "Delivery Partner Setup", 24f);
        h.setPadding(0, PortalUiHelper.dp(this, 4), 0, PortalUiHelper.dp(this, 10));
        root.addView(h);

        String sel = step == 0 ? "1. Welcome" : (step == 1 ? "2. Vehicle" : (step == 2 ? "3. NID/Docs" : "4. Approval"));
        root.addView(PortalUiHelper.filterRow(this,
                Arrays.asList("1. Welcome", "2. Vehicle", "3. NID/Docs", "4. Approval"),
                sel, picked -> {
                    if (picked.startsWith("1")) step = 0;
                    else if (picked.startsWith("2")) step = 1;
                    else if (picked.startsWith("3")) step = 2;
                    else step = 3;
                    render();
                }));

        if (step == 0) {
            LinearLayout card = PortalUiHelper.glassCard(this, true);
            card.addView(PortalUiHelper.cardTitle(this, "Deliver Verified Medicines Across Dhaka"));
            card.addView(PortalUiHelper.body(this,
                    "Earn ৳50–৳90 per Dhaka express trip with thermal pouch cold-chain handling bonuses and instant bKash/Nagad settlement.",
                    true));
            card.addView(PortalUiHelper.horizontalWrapRow(this,
                    PortalUiHelper.pillButton(this, "Apply as New Rider", true, v -> { step = 1; render(); }),
                    PortalUiHelper.pillButton(this, "Sign In to Rider Portal", false, v -> {
                        NavigationCoordinator.routeToRoleLogin(this, PortalRole.RIDER, false);
                        finish();
                    })));
            root.addView(card);
        } else if (step == 1) {
            LinearLayout card = PortalUiHelper.glassCard(this, false);
            card.addView(PortalUiHelper.cardTitle(this, "Personal & Vehicle Registration"));
            CurrentSession onbSess = AuthSessionManager.getInstance(this).getOnboardingOrActiveSession();
            EditText etName = new EditText(this);
            etName.setHint("Full Name (as on NID)");
            if (onbSess != null && !onbSess.getFullName().isEmpty()) etName.setText(onbSess.getFullName());
            etName.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));
            EditText etPhone = new EditText(this);
            etPhone.setHint("Mobile (+8801XXXXXXXXX)");
            if (onbSess != null && !onbSess.getPhone().isEmpty()) etPhone.setText(onbSess.getPhone());
            etPhone.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));
            EditText etVehicle = new EditText(this);
            etVehicle.setHint("Vehicle (Motorbike / E-Bike / Bicycle)");
            etVehicle.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));
            EditText etPlate = new EditText(this);
            etPlate.setHint("Registration Plate");
            etPlate.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

            card.addView(etName);
            card.addView(etPhone);
            card.addView(etVehicle);
            card.addView(etPlate);
            card.addView(PortalUiHelper.horizontalWrapRow(this,
                    PortalUiHelper.pillButton(this, "Save & Upload KYC Docs", true, v -> {
                        String n = etName.getText().toString().trim();
                        String ph = etPhone.getText().toString().trim();
                        String veh = etVehicle.getText().toString().trim();
                        String pl = etPlate.getText().toString().trim();
                        if (n.isEmpty() || ph.isEmpty()) {
                            Toast.makeText(this, "Full name and phone are required.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        draftApplicant = new DemoModels.RiderApplicant(
                                "RIDER-" + (System.currentTimeMillis() % 100000L),
                                n, ph, veh, pl, "Mirpur & Dhanmondi", "Pending KYC", 5.0, 0);
                        if (!AppRuntimeConfig.isProductionMode()) {
                            DemoEcosystemRepository.getInstance().getRiders().add(0, draftApplicant);
                            DemoEcosystemRepository.getInstance().notifyExternalChange();
                        }
                        step = 2;
                        render();
                    })));
            root.addView(card);
        } else if (step == 2) {
            addDoc(root, "Bangladesh National ID (Front & Back)", nidDoc, () -> triggerPick(0));
            addDoc(root, "BRTA Driving License & Vehicle Bluebook", licenseDoc, () -> triggerPick(1));
            LinearLayout go = PortalUiHelper.glassCard(this, false);
            go.addView(PortalUiHelper.pillButton(this, "Submit KYC for Admin Approval", true, v -> {
                if (AppRuntimeConfig.isProductionMode()) {
                    CurrentSession sess = AuthSessionManager.getInstance(this).getOnboardingOrActiveSession();
                    if (sess == null || sess.isGuest()) {
                        Toast.makeText(this, "Sign in with your Rider account before submitting KYC.", Toast.LENGTH_LONG).show();
                        NavigationCoordinator.routeToRoleLogin(this, PortalRole.RIDER, false);
                        return;
                    }
                    if (draftApplicant == null || (!nidDoc && uploadedDocs.isEmpty())) {
                        Toast.makeText(this, "Complete vehicle details and attach NID first.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    RepositoryProvider.governance(this).submitRiderKycApplication(draftApplicant, uploadedDocs, res -> {
                        if (res.status == ServiceResult.Status.LOADING) return;
                        if (res.isSuccess()) {
                            step = 3;
                            render();
                        } else {
                            Toast.makeText(this, res.errorMessage != null ? res.errorMessage : "Submission failed", Toast.LENGTH_LONG).show();
                        }
                    });
                    return;
                }
                licenseDoc = true;
                step = 3;
                render();
            }));
            root.addView(go);
        } else {
            LinearLayout card = PortalUiHelper.glassCard(this, true);
            card.addView(PortalUiHelper.cardTitle(this, "Fleet KYC Approval Preview"));
            card.addView(PortalUiHelper.statusBadge(this, kycState, "Verified".equals(kycState) ? "accent" : "warn"));
            card.addView(PortalUiHelper.horizontalWrapRow(this,
                    PortalUiHelper.pillButton(this, "Refresh Approval Status", true, v -> {
                        AuthSessionManager auth = AuthSessionManager.getInstance(this);
                        if (auth.getOnboardingOrActiveSession() == null) {
                            NavigationCoordinator.routeToRoleLogin(this, PortalRole.RIDER, false);
                            finish();
                            return;
                        }
                        auth.refreshActiveSession(PortalRole.RIDER, new AuthSessionManager.DetailedAuthCallback() {
                            @Override
                            public void onResolved(com.getmedbd.core.auth.AuthResolution res) {
                                if (res.outcome == com.getmedbd.core.auth.AuthResolution.Outcome.AUTHORIZED) {
                                    NavigationCoordinator.routeForResolution(RiderOnboardingActivity.this, res);
                                } else {
                                    Toast.makeText(RiderOnboardingActivity.this,
                                            res.message != null ? res.message : "Still pending Admin review.",
                                            Toast.LENGTH_LONG).show();
                                    render();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                Toast.makeText(RiderOnboardingActivity.this, message, Toast.LENGTH_LONG).show();
                            }
                        });
                    })));
            root.addView(card);
        }
    }

    private void triggerPick(int slot) {
        pickingSlot = slot;
        if (AppRuntimeConfig.isProductionMode()) {
            pickDocLauncher.launch("*/*");
        } else {
            uploadDoc(Uri.EMPTY, slot);
        }
    }

    private void uploadDoc(@NonNull Uri uri, int slot) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.storage(this).uploadPrivateFile(
                    StorageContract.BUCKET_RIDER_DOCS,
                    "rider_kyc_" + slot + "_" + System.currentTimeMillis() + ".jpg",
                    uri,
                    res -> {
                        if (res.status == ServiceResult.Status.LOADING) return;
                        if (res.isSuccess() && res.data != null) {
                            uploadedDocs.add(res.data);
                            if (slot == 0) nidDoc = true;
                            else licenseDoc = true;
                            Toast.makeText(this, "KYC document uploaded securely.", Toast.LENGTH_SHORT).show();
                            render();
                        } else {
                            Toast.makeText(this, res.errorMessage != null ? res.errorMessage : "Upload failed.", Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            if (slot == 0) nidDoc = !nidDoc;
            else licenseDoc = !licenseDoc;
            render();
        }
    }

    private void addDoc(@NonNull LinearLayout root, @NonNull String label, boolean done, @NonNull Runnable toggle) {
        LinearLayout card = PortalUiHelper.glassCard(this, false);
        card.addView(PortalUiHelper.cardTitle(this, label));
        card.addView(PortalUiHelper.statusBadge(this, done ? "Uploaded" : "Required Upload", done ? "accent" : "warn"));
        card.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, done ? "Replace Document" : "Upload Document", !done, v -> toggle.run())));
        root.addView(card);
    }
}
