package com.getmedbd.portals.admin.dashboard;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;

import com.getmedbd.R;
import com.getmedbd.databinding.ActivityAdminDashboardBinding;
import com.getmedbd.portals.admin.base.AdminHostNavigator;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.complaints.ComplaintsFragment;
import com.getmedbd.portals.admin.medicines.AdminMedicinesFragment;
import com.getmedbd.portals.admin.orders.AdminOrdersFragment;
import com.getmedbd.portals.admin.payments.PaymentsFragment;
import com.getmedbd.portals.admin.pharmacies.AdminPharmaciesFragment;
import com.getmedbd.portals.admin.prescriptions.AdminPrescriptionsFragment;
import com.getmedbd.portals.admin.reports.ReportsFragment;
import com.getmedbd.portals.admin.users.UsersFragment;
import com.google.android.material.navigation.NavigationView;

/**
 * Host Activity for the Admin Portal.
 * Implements {@link AdminHostNavigator} to coordinate DrawerLayout navigation,
 * toolbar updates, and fragment transactions across all Admin sections.
 */
public class AdminDashboardActivity extends AppCompatActivity
        implements AdminHostNavigator, NavigationView.OnNavigationItemSelectedListener {

    private static final String STATE_CURRENT_SECTION = "state_current_section";

    private ActivityAdminDashboardBinding binding;
    private ActionBarDrawerToggle drawerToggle;
    private AdminSection currentSection = AdminSection.DASHBOARD;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupToolbarAndDrawer();
        setupBackNavigation();

        if (savedInstanceState == null) {
            navigateToSection(AdminSection.DASHBOARD);
        } else {
            String savedName = savedInstanceState.getString(STATE_CURRENT_SECTION);
            if (savedName != null) {
                currentSection = AdminSection.valueOf(savedName);
            }
            binding.adminNavigationView.setCheckedItem(currentSection.getMenuItemId());
            updateToolbarTitle(getString(currentSection.getTitleRes()));
        }
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        drawerToggle.syncState();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CURRENT_SECTION, currentSection.name());
    }

    @Override
    public void updateToolbarTitle(@NonNull String title) {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        } else {
            binding.adminToolbar.setTitle(title);
        }
    }

    @Override
    public void navigateToSection(@NonNull AdminSection section) {
        currentSection = section;
        Fragment targetFragment = createFragmentForSection(section);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.adminFragmentContainer, targetFragment, section.name())
                .commit();

        binding.adminNavigationView.setCheckedItem(section.getMenuItemId());
        updateToolbarTitle(getString(section.getTitleRes()));
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        AdminSection selected = AdminSection.fromMenuItemId(item.getItemId());
        if (selected != null && selected != currentSection) {
            navigateToSection(selected);
        }
        binding.adminDrawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void setupToolbarAndDrawer() {
        setSupportActionBar(binding.adminToolbar);

        drawerToggle = new ActionBarDrawerToggle(
                this,
                binding.adminDrawerLayout,
                binding.adminToolbar,
                R.string.admin_drawer_open,
                R.string.admin_drawer_close
        );
        drawerToggle.getDrawerArrowDrawable().setColor(
                ContextCompat.getColor(this, R.color.white)
        );
        binding.adminDrawerLayout.addDrawerListener(drawerToggle);
        binding.adminNavigationView.setNavigationItemSelectedListener(this);
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.adminDrawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.adminDrawerLayout.closeDrawer(GravityCompat.START);
                } else if (currentSection != AdminSection.DASHBOARD) {
                    navigateToSection(AdminSection.DASHBOARD);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @NonNull
    private Fragment createFragmentForSection(@NonNull AdminSection section) {
        switch (section) {
            case USERS:
                return new UsersFragment();
            case PHARMACIES:
                return new AdminPharmaciesFragment();
            case MEDICINES:
                return new AdminMedicinesFragment();
            case ORDERS:
                return new AdminOrdersFragment();
            case PRESCRIPTIONS:
                return new AdminPrescriptionsFragment();
            case PAYMENTS:
                return new PaymentsFragment();
            case COMPLAINTS:
                return new ComplaintsFragment();
            case REPORTS:
                return new ReportsFragment();
            case DASHBOARD:
            default:
                return new AdminHomeFragment();
        }
    }
}
