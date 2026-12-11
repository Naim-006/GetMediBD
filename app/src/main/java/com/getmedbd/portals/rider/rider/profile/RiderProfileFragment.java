package com.getmedbd.portals.rider.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.getmedbd.adb.auth.LoginActivity;
import com.getmedbd.db.models.Rider;
import com.getmedbd.portals.rider.data.RiderRepository;
import com.getmedbd.portals.rider.onboarding.RiderOnboardingActivity;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.Locale;

/**
 * Primary Profile Tab for Rider Portal (mirrors & launches RiderProfileActivity + Onboarding + Account actions).
 */
public class RiderProfileFragment extends Fragment {

    private LinearLayout root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout content = new LinearLayout(requireContext());
        root = content;
        return PortalUiHelper.createScrollRoot(requireContext(), content);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (root != null) render();
    }

    private void render() {
        root.removeAllViews();
        Rider rider = RiderRepository.getInstance().getCurrentRider();

        root.addView(PortalUiHelper.eyebrow(requireContext(), "RIDER ACCOUNT & COMPLIANCE"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Partner Profile", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 10));
        root.addView(title);

        if (rider != null) {
            LinearLayout idCard = PortalUiHelper.glassCard(requireContext(), true);
            idCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), rider.getName() + " (#" + rider.getId() + ")"),
                    PortalUiHelper.statusBadge(requireContext(), rider.isAvailable() ? "ON DUTY" : "OFFLINE",
                            rider.isAvailable() ? "accent" : "warn")));
            idCard.addView(PortalUiHelper.body(requireContext(),
                    String.format(Locale.US, "Vehicle: %s (%s)\nPhone: %s · Email: %s\nNID: %s (Verified)\nDriving License: %s (Verified)\nRating: ★ %.1f · Completed Trips: %d",
                            rider.getVehicleType(), rider.getVehiclePlateNumber(),
                            rider.getPhone(), rider.getEmail(),
                            rider.getNidNumber(), rider.getDrivingLicenseNumber(),
                            rider.getRating(), rider.getTotalDeliveries()),
                    true));
            idCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Edit Vehicle & Info", true,
                            v -> startActivity(new Intent(requireContext(), RiderProfileActivity.class))),
                    PortalUiHelper.pillButton(requireContext(), "KYC Onboarding", false,
                            v -> startActivity(new Intent(requireContext(), RiderOnboardingActivity.class)))));
            root.addView(idCard);
        }

        LinearLayout sys = PortalUiHelper.glassCard(requireContext(), false);
        sys.addView(PortalUiHelper.cardTitle(requireContext(), "Account & Support"));
        sys.addView(PortalUiHelper.body(requireContext(), "Rider Dispatch Support: +880 9612-880911 · bKash Payout Active", true));
        sys.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Log Out", false, v -> confirmLogout())));
        root.addView(sys);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Log Out of Rider Portal?")
                .setMessage("Your active rider session will be cleared.")
                .setPositiveButton("Log Out", (d, w) -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(requireContext());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
