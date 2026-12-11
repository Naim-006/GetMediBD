package com.getmedbd.portals.pharmacy.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.adb.auth.LoginActivity;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.portals.pharmacy.onboarding.PharmacyOnboardingActivity;
import com.getmedbd.ui.components.AmbientBokehView;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Complete Pharmacy Profile, DGDA/PCB Compliance, Operating Hours, Holiday Mode,
 * Delivery Coverage, Staff Management & Settings Activity.
 */
public class PharmacyProfileActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout content;
    private double minOrderAmount = 150;
    private boolean holidayClosed = false;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.PHARMACY;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundResource(R.drawable.bg_canvas_botanical);
        frame.addView(new AmbientBokehView(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        GlassMotionHelper.applyTopStatusInsets(wrapper, 8);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(PortalUiHelper.dp(this, 18), PortalUiHelper.dp(this, 8), PortalUiHelper.dp(this, 18), PortalUiHelper.dp(this, 8));

        ImageButton back = new ImageButton(this);
        int sz = PortalUiHelper.dp(this, 40);
        back.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        back.setBackgroundResource(R.drawable.bg_pill_glass);
        back.setImageResource(R.drawable.ic_gm_chevron_left);
        back.setColorFilter(ContextCompat.getColor(this, R.color.gm_text_primary));
        back.setPadding(PortalUiHelper.dp(this, 10), PortalUiHelper.dp(this, 10), PortalUiHelper.dp(this, 10), PortalUiHelper.dp(this, 10));
        GlassMotionHelper.attachSpringPress(back);
        back.setOnClickListener(v -> finish());

        TextView title = PortalUiHelper.serifTitle(this, "Pharmacy Profile & Ops", 24f);
        title.setPadding(PortalUiHelper.dp(this, 12), 0, 0, 0);
        topBar.addView(back);
        topBar.addView(title);
        wrapper.addView(topBar);

        content = new LinearLayout(this);
        ScrollView scroll = PortalUiHelper.createScrollRoot(this, content);
        wrapper.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        frame.addView(wrapper, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        render();
    }

    private void render() {
        content.removeAllViews();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        Pharmacy active = repo.getActivePharmacy();
        if (active == null) return;

        // Profile Summary & Licenses
        LinearLayout idCard = PortalUiHelper.glassCard(this, true);
        idCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.cardTitle(this, active.getName() + " · " + active.getBranch()),
                PortalUiHelper.statusBadge(this, holidayClosed ? "HOLIDAY" : (active.isOpen() ? "OPEN" : "SUSPENDED"),
                        holidayClosed ? "warn" : (active.isOpen() ? "accent" : "error"))));
        idCard.addView(PortalUiHelper.body(this,
                "Address: " + active.getAddress()
                        + "\nDGDA License: " + active.getDgdaLicense()
                        + "\nPharmacist PCB: " + active.getPharmacistReg()
                        + "\nHours: " + active.getOperatingHours()
                        + "\nCold-Chain 2°C–8°C: " + (active.isColdChainCapable() ? "Certified Active" : "Standard Ambient"),
                true));
        idCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Edit Hours & Info", true, v -> showEditBranchDialog(repo, active)),
                PortalUiHelper.pillButton(this, holidayClosed ? "Resume Open" : "Holiday Pause", false, v -> {
                    holidayClosed = !holidayClosed;
                    active.setOpen(!holidayClosed);
                    repo.notifyExternalChange();
                })));
        content.addView(idCard);

        // Delivery Coverage & Min Order
        LinearLayout covCard = PortalUiHelper.glassCard(this, false);
        covCard.addView(PortalUiHelper.cardTitle(this, "Delivery Coverage & Minimum Order"));
        covCard.addView(PortalUiHelper.body(this,
                "Coverage Radius: 6.5 km (" + active.getBranch() + " & adjacent Dhaka zones)\nMinimum Order: "
                        + CurrencyUtils.formatBdt(minOrderAmount) + "  ·  Express Fee: " + CurrencyUtils.formatBdt(active.getDeliveryFee()),
                true));
        covCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Min Order: ৳150", minOrderAmount == 150, v -> { minOrderAmount = 150; render(); }),
                PortalUiHelper.pillButton(this, "Min Order: ৳300", minOrderAmount == 300, v -> { minOrderAmount = 300; render(); })));
        content.addView(covCard);

        // Staff & Pharmacists
        LinearLayout staffCard = PortalUiHelper.glassCard(this, false);
        staffCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.cardTitle(this, "Branch Staff & Pharmacists"),
                PortalUiHelper.pillButton(this, "+ Add Staff", true, v -> showAddStaffDialog(repo))));
        for (DemoModels.StaffMember s : repo.getPharmacyStaff()) {
            LinearLayout row = PortalUiHelper.horizontalWrapRow(this,
                    PortalUiHelper.body(this, s.name + " (" + s.role + ")\n" + s.phone, false),
                    PortalUiHelper.pillButton(this, s.active ? "Active" : "Inactive", s.active, v -> {
                        s.active = !s.active;
                        repo.notifyExternalChange();
                    }));
            staffCard.addView(row);
        }
        content.addView(staffCard);

        // Theme, KYC Onboarding, Support & Logout
        LinearLayout sysCard = PortalUiHelper.glassCard(this, false);
        sysCard.addView(PortalUiHelper.cardTitle(this, "Partner Settings & Support"));
        sysCard.addView(PortalUiHelper.body(this, "Care Support: partner-desk@getmedibd.com · SLA < 5 mins (Demo)", true));
        sysCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "KYC Onboarding", false, v -> startActivity(new Intent(this, PharmacyOnboardingActivity.class))),
                PortalUiHelper.pillButton(this, "Log Out", false, v -> confirmLogout())));
        content.addView(sysCard);
    }

    private void showEditBranchDialog(@NonNull DemoEcosystemRepository repo, @NonNull Pharmacy p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = PortalUiHelper.dp(this, 18);
        box.setPadding(pad, pad, pad, PortalUiHelper.dp(this, 8));

        EditText etHours = new EditText(this);
        etHours.setHint("Operating Hours");
        etHours.setText(p.getOperatingHours());

        EditText etAddr = new EditText(this);
        etAddr.setHint("Branch Address");
        etAddr.setText(p.getAddress());

        box.addView(etHours);
        box.addView(etAddr);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Branch Details")
                .setView(box)
                .setPositiveButton("Save", (dialog, which) -> {
                    p.setOperatingHours(etHours.getText().toString().trim());
                    p.setAddress(etAddr.getText().toString().trim());
                    repo.notifyExternalChange();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showAddStaffDialog(@NonNull DemoEcosystemRepository repo) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = PortalUiHelper.dp(this, 18);
        box.setPadding(pad, pad, pad, PortalUiHelper.dp(this, 8));

        EditText etName = new EditText(this);
        etName.setHint("Staff Name");
        EditText etRole = new EditText(this);
        etRole.setHint("Role (e.g., Night Shift Pharmacist)");
        EditText etPhone = new EditText(this);
        etPhone.setHint("Phone (+880)");

        box.addView(etName);
        box.addView(etRole);
        box.addView(etPhone);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Branch Staff")
                .setView(box)
                .setPositiveButton("Add", (dialog, which) -> {
                    String n = etName.getText().toString().trim();
                    if (n.isEmpty()) return;
                    repo.getPharmacyStaff().add(new DemoModels.StaffMember(
                            "STF-" + (repo.getPharmacyStaff().size() + 1),
                            n,
                            etRole.getText().toString().trim().isEmpty() ? "Dispenser" : etRole.getText().toString().trim(),
                            etPhone.getText().toString().trim(),
                            true));
                    repo.notifyExternalChange();
                    Toast.makeText(this, "Added staff member " + n, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Log Out of Pharmacy Partner Console?")
                .setMessage("Your partner session will be cleared.")
                .setPositiveButton("Log Out", (dialog, which) -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(this).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(this);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
