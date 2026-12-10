package com.getmedbd.portals.pharmacy.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.portals.pharmacy.earnings.EarningsFragment;
import com.getmedbd.portals.pharmacy.onboarding.PharmacyOnboardingActivity;
import com.getmedbd.portals.pharmacy.prescriptions.PharmacyPrescriptionsFragment;
import com.getmedbd.portals.pharmacy.profile.PharmacyProfileActivity;
import com.getmedbd.portals.pharmacy.reviews.PharmacyReviewsFragment;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.Arrays;

/**
 * Pharmacy Business Hub uniting secondary operational & growth destinations:
 * Rx Desk | Earnings & Promos | Reviews | Store Settings & Licensing.
 */
public class PharmacyBusinessFragment extends Fragment {

    private LinearLayout tabsHost;
    private FrameLayoutContainer childHost;
    private String selectedSubTab = "Rx Desk";

    private static class FrameLayoutContainer {
        final android.widget.FrameLayout frame;
        FrameLayoutContainer(android.widget.FrameLayout frame) { this.frame = frame; }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout headerWrap = new LinearLayout(requireContext());
        headerWrap.setOrientation(LinearLayout.VERTICAL);
        int h = PortalUiHelper.dp(requireContext(), 16);
        headerWrap.setPadding(h, PortalUiHelper.dp(requireContext(), 6), h, 0);

        headerWrap.addView(PortalUiHelper.eyebrow(requireContext(), "BUSINESS & CLINICAL DESK"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Business Management", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 2), 0, PortalUiHelper.dp(requireContext(), 8));
        headerWrap.addView(title);

        tabsHost = new LinearLayout(requireContext());
        tabsHost.setOrientation(LinearLayout.VERTICAL);
        headerWrap.addView(tabsHost);
        root.addView(headerWrap);

        android.widget.FrameLayout frame = new android.widget.FrameLayout(requireContext());
        frame.setId(View.generateViewId());
        root.addView(frame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        childHost = new FrameLayoutContainer(frame);

        if (savedInstanceState != null) {
            selectedSubTab = savedInstanceState.getString("biz_sub", "Rx Desk");
        }
        renderSubTabs();
        showSelectedChild();
        return root;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("biz_sub", selectedSubTab);
    }

    public void selectSubTab(@NonNull String subTab) {
        selectedSubTab = subTab;
        if (tabsHost != null && childHost != null && isAdded()) {
            renderSubTabs();
            showSelectedChild();
        }
    }

    private void renderSubTabs() {
        tabsHost.removeAllViews();
        tabsHost.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("Rx Desk", "Earnings", "Reviews", "Settings"),
                selectedSubTab, this::selectSubTab));
    }

    private void showSelectedChild() {
        if ("Settings".equals(selectedSubTab)) {
            getChildFragmentManager()
                    .beginTransaction()
                    .replace(childHost.frame.getId(), new StoreSettingsQuickFragment())
                    .commit();
            return;
        }
        Fragment f;
        if ("Earnings".equals(selectedSubTab)) f = new EarningsFragment();
        else if ("Reviews".equals(selectedSubTab)) f = new PharmacyReviewsFragment();
        else f = new PharmacyPrescriptionsFragment();

        getChildFragmentManager()
                .beginTransaction()
                .replace(childHost.frame.getId(), f)
                .commit();
    }

    public static class StoreSettingsQuickFragment extends Fragment {
        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            LinearLayout content = new LinearLayout(requireContext());
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), true);
            card.addView(PortalUiHelper.cardTitle(requireContext(), "Branch Profile, Staff & Compliance"));
            card.addView(PortalUiHelper.body(requireContext(),
                    "Manage DGDA & PCB licenses, operating hours, holiday pause, delivery coverage radius, minimum order rules, and branch staff.",
                    true));
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Open Pharmacy Profile", true,
                            v -> startActivity(new Intent(requireContext(), PharmacyProfileActivity.class))),
                    PortalUiHelper.pillButton(requireContext(), "KYC Onboarding", false,
                            v -> startActivity(new Intent(requireContext(), PharmacyOnboardingActivity.class)))));
            content.addView(card);
            return PortalUiHelper.createScrollRoot(requireContext(), content);
        }
    }
}
