package com.getmedbd.portals.customer.prescription;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.FragmentPrescriptionBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Customer Prescription Upload, Private Storage Attachment, Pharmacist Queue & History Fragment.
 */
public class PrescriptionFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentPrescriptionBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<DemoModels.DetectedLine> draftLines = new ArrayList<>();
    private String selectedPharmacyId = "p1";
    @Nullable
    private Uri selectedRxUri = null;
    @Nullable
    private StorageContract.UploadedObject pendingUploadedAttachment = null;
    private String ocrDoctor = "Uploaded Prescription";
    private String ocrHospital = "Pending Registered Pharmacist Check";

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && binding != null) {
                    selectedRxUri = uri;
                    showStep(1);
                }
            });

    private final ActivityResultLauncher<Void> takeCameraPreviewLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null && isAdded()) {
                    Uri cached = saveCameraBitmap(bitmap);
                    if (cached != null) {
                        selectedRxUri = cached;
                        showStep(1);
                    } else {
                        Toast.makeText(requireContext(), "Unable to save captured image.", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Nullable
    private Runnable pendingPermissionAction = null;

    private final ActivityResultLauncher<String[]> requestPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = true;
                for (Boolean v : result.values()) {
                    if (v == null || !v) {
                        granted = false;
                        break;
                    }
                }
                if (granted && pendingPermissionAction != null) {
                    Runnable action = pendingPermissionAction;
                    pendingPermissionAction = null;
                    action.run();
                } else if (!granted && isAdded()) {
                    pendingPermissionAction = null;
                    Toast.makeText(requireContext(), "Permission is required to continue.", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPrescriptionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.rxRoot, 6);

        GlassMotionHelper.attachSpringPress(binding.btnRxCamera);
        GlassMotionHelper.attachSpringPress(binding.btnRxGallery);
        GlassMotionHelper.attachSpringPress(binding.btnRxQuickDemoScan);
        GlassMotionHelper.attachSpringPress(binding.btnRxRetake);
        GlassMotionHelper.attachSpringPress(binding.btnRxConfirmScan);
        GlassMotionHelper.attachSpringPress(binding.btnRxSubmitToDesk);

        if (AppRuntimeConfig.isProductionMode()) {
            binding.btnRxCamera.setOnClickListener(v -> launchCameraWithPermission());
            binding.btnRxGallery.setOnClickListener(v -> launchGalleryWithPermission());
            binding.btnRxQuickDemoScan.setVisibility(View.GONE);
            binding.btnRxConfirmScan.setText("Scan & Verify Prescription");
        } else {
            View.OnClickListener toPreview = v -> showStep(1);
            binding.btnRxCamera.setOnClickListener(toPreview);
            binding.btnRxGallery.setOnClickListener(toPreview);
            binding.btnRxQuickDemoScan.setOnClickListener(toPreview);
        }
        binding.btnRxRetake.setOnClickListener(v -> {
            selectedRxUri = null;
            showStep(0);
        });
        binding.btnRxConfirmScan.setOnClickListener(v -> startUploadOrDemoScan());
        binding.btnRxSubmitToDesk.setOnClickListener(v -> submitPrescription());

        renderHistory();
    }

    @Nullable
    private Uri saveCameraBitmap(@NonNull Bitmap bmp) {
        try {
            File out = new File(requireContext().getCacheDir(), "rx_capture_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            }
            return Uri.fromFile(out);
        } catch (Exception e) {
            return null;
        }
    }

    private void launchCameraWithPermission() {
        runWithPermissions(new String[]{Manifest.permission.CAMERA}, () -> takeCameraPreviewLauncher.launch(null));
    }

    private void launchGalleryWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runWithPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES}, () -> pickGalleryLauncher.launch("image/*"));
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            // GetContent works without storage permission on most devices, but request when needed for older OS.
            String perm = Manifest.permission.READ_EXTERNAL_STORAGE;
            if (ContextCompat.checkSelfPermission(requireContext(), perm) == PackageManager.PERMISSION_GRANTED) {
                pickGalleryLauncher.launch("image/*");
            } else {
                runWithPermissions(new String[]{perm}, () -> pickGalleryLauncher.launch("image/*"));
            }
        } else {
            pickGalleryLauncher.launch("image/*");
        }
    }

    private void runWithPermissions(@NonNull String[] permissions, @NonNull Runnable action) {
        List<String> missing = new ArrayList<>();
        for (String p : permissions) {
            if (ContextCompat.checkSelfPermission(requireContext(), p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (missing.isEmpty()) {
            action.run();
            return;
        }
        pendingPermissionAction = action;
        requestPermissionsLauncher.launch(missing.toArray(new String[0]));
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        renderHistory();
    }

    @Override
    public void onStop() {
        if (scanBeamAnimator != null) {
            scanBeamAnimator.cancel();
            scanBeamAnimator = null;
        }
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (binding != null) renderHistory();
    }

    private android.animation.ObjectAnimator scanBeamAnimator;

    private void showStep(int step) {
        if (scanBeamAnimator != null && step != 2) {
            scanBeamAnimator.cancel();
            scanBeamAnimator = null;
        }
        binding.rxStepLanding.setVisibility(step == 0 ? View.VISIBLE : View.GONE);
        binding.rxStepPreview.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        binding.rxStepScanning.setVisibility(step == 2 ? View.VISIBLE : View.GONE);
        binding.rxStepReview.setVisibility(step == 3 ? View.VISIBLE : View.GONE);

        View active = step == 0 ? binding.rxStepLanding
                : step == 1 ? binding.rxStepPreview
                : step == 2 ? binding.rxStepScanning
                : binding.rxStepReview;
        GlassMotionHelper.animateEntrance(active, 0);
    }

    private void startUploadOrDemoScan() {
        if (AppRuntimeConfig.isProductionMode()) {
            startRealUploadToPharmacist();
            return;
        }
        startSimulatedScan();
    }

    private void startRealUploadToPharmacist() {
        CurrentSession sess = AuthSessionManager.getInstance(requireContext()).getSession();
        if (sess == null || sess.isGuest()) {
            Toast.makeText(requireContext(), "Sign in as a Customer to upload prescriptions.", Toast.LENGTH_SHORT).show();
            NavigationCoordinator.routeToRoleLogin(requireContext(), PortalRole.CUSTOMER, false);
            return;
        }
        if (selectedRxUri == null) {
            Toast.makeText(requireContext(), "Select a prescription image first.", Toast.LENGTH_SHORT).show();
            showStep(0);
            return;
        }

        showStep(2);
        binding.lottieRxScan.playAnimation();
        scanBeamAnimator = GlassMotionHelper.startScanSweep(binding.rxScanBeamView, 136f);

        String subPath = "rx_" + System.currentTimeMillis() + ".jpg";
        RepositoryProvider.storage(requireContext()).uploadPrivateFile(
                StorageContract.BUCKET_PRESCRIPTIONS, subPath, selectedRxUri,
                upRes -> {
                    if (!isAdded() || binding == null) return;
                    if (upRes.status == ServiceResult.Status.LOADING) return;
                    if (!upRes.isSuccess() || upRes.data == null) {
                        binding.lottieRxScan.cancelAnimation();
                        showStep(1);
                        Toast.makeText(requireContext(),
                                upRes.errorMessage != null ? upRes.errorMessage : "Prescription upload failed.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    pendingUploadedAttachment = upRes.data;
                    if (com.getmedbd.adb.ai.HybridOcrBridge.isOcrEnabled(requireContext())) {
                        com.getmedbd.adb.ai.HybridOcrBridge.extractPrescription(
                                requireContext(), selectedRxUri,
                                new com.getmedbd.adb.ai.GeminiOcrService.Callback() {
                                    @Override
                                    public void onSuccess(@NonNull com.getmedbd.adb.ai.GeminiOcrService.OcrResult result) {
                                        if (!isAdded() || binding == null) return;
                                        binding.lottieRxScan.cancelAnimation();
                                        ocrDoctor = result.doctorName;
                                        ocrHospital = result.hospital;
                                        draftLines.clear();
                                        draftLines.addAll(result.lines);
                                        renderDraftReview();
                                        showStep(3);
                                        Toast.makeText(requireContext(),
                                                "AI extracted " + result.lines.size() + " medicine(s). Verify before submitting.",
                                                Toast.LENGTH_LONG).show();
                                    }

                                    @Override
                                    public void onError(@NonNull String message) {
                                        if (!isAdded() || binding == null) return;
                                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                                        submitUploadedPrescription(sess, Collections.emptyList(), upRes.data);
                                    }
                                });
                        return;
                    }
                    submitUploadedPrescription(sess, Collections.emptyList(), upRes.data);
                });
    }

    private void submitUploadedPrescription(
            @NonNull CurrentSession sess,
            @NonNull List<DemoModels.DetectedLine> lines,
            @Nullable StorageContract.UploadedObject attachment
    ) {
        if (attachment == null) {
            binding.lottieRxScan.cancelAnimation();
            showStep(1);
            Toast.makeText(requireContext(), "Missing uploaded prescription attachment.", Toast.LENGTH_SHORT).show();
            return;
        }
        String area = DemoEcosystemRepository.getInstance().getSelectedArea();
        binding.btnRxSubmitToDesk.setEnabled(false);
        RepositoryProvider.prescriptions(requireContext()).submitPrescriptionWithAttachment(
                selectedPharmacyId,
                sess.getFullName().isEmpty() ? "Customer" : sess.getFullName(),
                area,
                ocrDoctor,
                ocrHospital,
                lines,
                attachment,
                rxRes -> {
                    if (!isAdded() || binding == null) return;
                    if (rxRes.status == ServiceResult.Status.LOADING) return;
                    binding.btnRxSubmitToDesk.setEnabled(true);
                    binding.lottieRxScan.cancelAnimation();
                    showStep(0);
                    if (rxRes.isSuccess() && rxRes.data != null) {
                        selectedRxUri = null;
                        pendingUploadedAttachment = null;
                        Toast.makeText(requireContext(),
                                "Rx #" + rxRes.data.id + " submitted securely. Awaiting pharmacist review & quote.",
                                Toast.LENGTH_LONG).show();
                        renderHistory();
                    } else {
                        Toast.makeText(requireContext(),
                                rxRes.errorMessage != null ? rxRes.errorMessage : "Submission failed.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void startSimulatedScan() {
        if (!DemoEcosystemRepository.getInstance().getPlatformSettings().aiOcrSimulationEnabled) {
            Toast.makeText(requireContext(), "OCR Simulation disabled in SuperAdmin Settings", Toast.LENGTH_SHORT).show();
            return;
        }
        showStep(2);
        binding.lottieRxScan.playAnimation();
        scanBeamAnimator = GlassMotionHelper.startScanSweep(binding.rxScanBeamView, 136f);
        handler.postDelayed(() -> {
            if (binding == null) return;
            binding.lottieRxScan.cancelAnimation();
            draftLines.clear();
            draftLines.add(new DemoModels.DetectedLine("m3", "Seclo 20mg GastroCare", "1+0+1 Before Meal · 14 Days", 2, true, 72));
            draftLines.add(new DemoModels.DetectedLine("m5", "Brodil Respira Inhaler", "2 Puffs SOS", 1, true, 165));
            draftLines.add(new DemoModels.DetectedLine("m1", "Napa Extend Vial", "1+1+1 After Meal · Alt: Napa 500mg", 1, true, 185));
            renderDraftReview();
            showStep(3);
        }, 1200L);
    }

    private void renderDraftReview() {
        binding.rxExtractedLinesContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (DemoModels.DetectedLine line : draftLines) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_glass_subtle);
            int p = Math.round(12 * d);
            row.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(8 * d);
            row.setLayoutParams(lp);

            CheckBox cb = new CheckBox(requireContext());
            cb.setChecked(line.selected);
            cb.setOnCheckedChangeListener((b, checked) -> line.selected = checked);

            LinearLayout info = new LinearLayout(requireContext());
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView name = new TextView(requireContext());
            name.setText(line.name + " · " + CurrencyUtils.formatBdt(line.quotedPrice));
            name.setTextSize(13f);
            name.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));

            TextView dos = new TextView(requireContext());
            dos.setText(line.dosage);
            dos.setTextSize(11f);
            dos.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
            info.addView(name);
            info.addView(dos);

            TextView qty = new TextView(requireContext());
            qty.setText("×" + line.quantity + " (+)");
            qty.setTextSize(12f);
            qty.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_soft_sage));
            qty.setOnClickListener(v -> {
                line.quantity = (line.quantity % 5) + 1;
                qty.setText("×" + line.quantity + " (+)");
            });

            row.addView(cb);
            row.addView(info);
            row.addView(qty);
            binding.rxExtractedLinesContainer.addView(row);
        }

        binding.rxSelectPharmacyRow.removeAllViews();
        List<Pharmacy> phs = DemoEcosystemRepository.getInstance().getPharmacies();
        for (int i = 0; i < Math.min(3, phs.size()); i++) {
            Pharmacy p = phs.get(i);
            boolean active = p.getId().equals(selectedPharmacyId);
            TextView pill = new TextView(requireContext());
            pill.setText(p.getName());
            pill.setTextSize(11f);
            pill.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.gm_pill_primary_text : R.color.gm_text_primary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(12 * d), Math.round(7 * d), Math.round(12 * d), Math.round(7 * d));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.setMarginEnd(Math.round(6 * d));
            pill.setLayoutParams(plp);
            pill.setOnClickListener(v -> {
                selectedPharmacyId = p.getId();
                renderDraftReview();
            });
            binding.rxSelectPharmacyRow.addView(pill);
        }
    }

    private void submitPrescription() {
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        if (sess == null || sess.isGuest()) {
            Toast.makeText(requireContext(), "Sign in as a Customer to submit prescriptions.", Toast.LENGTH_SHORT).show();
            com.getmedbd.core.navigation.NavigationCoordinator.routeToRoleLogin(
                    requireContext(), com.getmedbd.core.session.PortalRole.CUSTOMER, false);
            return;
        }
        List<DemoModels.DetectedLine> selected = new ArrayList<>();
        for (DemoModels.DetectedLine l : draftLines) {
            if (l.selected) selected.add(l);
        }
        if (selected.isEmpty()) {
            Toast.makeText(requireContext(), "Select at least one item to submit.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (AppRuntimeConfig.isProductionMode()) {
            submitUploadedPrescription(sess, selected, pendingUploadedAttachment);
            return;
        }
        DemoModels.DemoPrescription rx = DemoEcosystemRepository.getInstance()
                .submitSimulatedPrescription(selectedPharmacyId, selected);
        showStep(0);
        Toast.makeText(requireContext(), "Rx #" + rx.id + " sent to Pharmacy Rx Desk!", Toast.LENGTH_SHORT).show();
    }

    private void renderHistory() {
        binding.rxHistoryContainer.removeAllViews();
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        if (sess == null || sess.isGuest()) {
            TextView tv = new TextView(requireContext());
            tv.setText("Sign in as a Customer to view and manage your prescription history.");
            tv.setTextSize(12.5f);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
            binding.rxHistoryContainer.addView(tv);
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        for (DemoModels.DemoPrescription rx : DemoEcosystemRepository.getInstance().getPrescriptions()) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            int p = Math.round(15 * d);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(10 * d);
            card.setLayoutParams(lp);

            TextView top = new TextView(requireContext());
            String ocrTag = rx.ocrConfidence > 0 ? (" · " + rx.ocrConfidence + "% OCR") : " · Pharmacist Check";
            top.setText("#" + rx.id + " · " + rx.status + ocrTag);
            top.setTextSize(11f);
            top.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_soft_sage));

            TextView doc = new TextView(requireContext());
            doc.setText(rx.doctorName + " · " + rx.hospital);
            doc.setTextSize(15f);
            doc.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
            doc.setPadding(0, Math.round(4 * d), 0, 0);

            TextView meta = new TextView(requireContext());
            meta.setText(rx.pharmacyName + " · " + rx.lines.size() + " items · " + rx.submittedAt);
            meta.setTextSize(11f);
            meta.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
            meta.setPadding(0, Math.round(3 * d), 0, 0);

            card.addView(top);
            card.addView(doc);
            card.addView(meta);
            GlassMotionHelper.attachSpringPress(card);
            card.setOnClickListener(v -> {
                Intent i = new Intent(requireContext(), PrescriptionDetailsActivity.class);
                i.putExtra(PrescriptionDetailsActivity.EXTRA_RX_ID, rx.id);
                startActivity(i);
            });
            binding.rxHistoryContainer.addView(card);
        }
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacksAndMessages(null);
        binding = null;
        super.onDestroyView();
    }
}
