package com.getmedbd.portals.rider.profile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.db.models.Rider;
import com.getmedbd.portals.rider.data.RiderRepository;
import com.getmedbd.portals.rider.onboarding.RiderOnboardingActivity;

/**
 * Rider Profile & Document Verification Activity
 * Responsible: Jhuma (252-15-713)
 */
public class RiderProfileActivity extends BaseActivity {

    @Override
    protected PortalRole requiredPortalRole() {
        return PortalRole.RIDER;
    }

    private TextView tvProfileName, tvProfileId, tvNid, tvLicense, tvPayoutSummary;
    private EditText etVehicleType, etVehiclePlate, etPhone, etEmail;
    private Button btnSaveProfile, btnBackDashboard, btnOnboardingPreview, btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        setContentView(R.layout.activity_rider_profile);

        initViews();
        loadProfileData();
    }

    private void initViews() {
        tvProfileName = findViewById(R.id.tv_profile_name);
        tvProfileId = findViewById(R.id.tv_profile_id);
        tvNid = findViewById(R.id.tv_nid);
        tvLicense = findViewById(R.id.tv_license);

        etVehicleType = findViewById(R.id.et_vehicle_type);
        etVehiclePlate = findViewById(R.id.et_vehicle_plate);
        etPhone = findViewById(R.id.et_phone);
        etEmail = findViewById(R.id.et_email);

        btnSaveProfile = findViewById(R.id.btn_save_profile);
        btnBackDashboard = findViewById(R.id.btn_back_dashboard);
        tvPayoutSummary = findViewById(R.id.tv_rider_payout_summary);
        btnOnboardingPreview = findViewById(R.id.btn_rider_onboarding_preview);
        btnLogout = findViewById(R.id.btn_rider_logout);

        btnBackDashboard.setOnClickListener(v -> finish());

        btnSaveProfile.setOnClickListener(v -> saveProfileData());
        btnOnboardingPreview.setOnClickListener(v -> startActivity(new Intent(this, RiderOnboardingActivity.class)));
        btnLogout.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Log Out of Rider Portal?")
                .setMessage("Your active rider session will be cleared.")
                .setPositiveButton("Log Out", (d, w) -> {
                    AuthSessionManager.getInstance(this).signOut(false);
                    NavigationCoordinator.routeToWelcome(this);
                })
                .setNegativeButton("Cancel", null)
                .show());
    }

    private void loadProfileData() {
        Rider rider = RiderRepository.getInstance().getCurrentRider();
        if (rider != null) {
            tvProfileName.setText(rider.getName());
            tvProfileId.setText("Partner ID: #" + rider.getId());
            tvNid.setText(rider.getNidNumber() + " (Verified ✔)");
            tvLicense.setText(rider.getDrivingLicenseNumber() + " (Verified ✔)");

            etVehicleType.setText(rider.getVehicleType());
            etVehiclePlate.setText(rider.getVehiclePlateNumber());
            etPhone.setText(rider.getPhone());
            etEmail.setText(rider.getEmail());
            if (tvPayoutSummary != null) {
                tvPayoutSummary.setText("Payout: bKash (" + rider.getPhone() + ") · ★ "
                        + rider.getRating() + " Rating · " + rider.getTotalDeliveries() + " Trips");
            }
        }
    }

    private void saveProfileData() {
        Rider rider = RiderRepository.getInstance().getCurrentRider();
        if (rider != null) {
            rider.setVehicleType(etVehicleType.getText().toString().trim());
            rider.setVehiclePlateNumber(etVehiclePlate.getText().toString().trim());
            rider.setPhone(etPhone.getText().toString().trim());
            rider.setEmail(etEmail.getText().toString().trim());

            Toast.makeText(this, "Profile and vehicle details updated successfully!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
