package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.databinding.ActivityAccountStatusBinding;
import com.getmedbd.portals.pharmacy.onboarding.PharmacyOnboardingActivity;
import com.getmedbd.portals.rider.onboarding.RiderOnboardingActivity;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Clean workspace gate screen displayed for pending partner approvals,
 * action-required KYC resubmissions, access denial, or suspended accounts.
 */
public class AccountStatusActivity extends BaseActivity {

    public static final String EXTRA_OUTCOME = "extra_outcome";
    public static final String EXTRA_PORTAL_ROLE = "extra_portal_role";
    public static final String EXTRA_MESSAGE = "extra_message";

    private ActivityAccountStatusBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAccountStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.accountStatusRoot, 8);
        GlassMotionHelper.attachSpringPress(binding.btnAccountStatusPrimary);
        GlassMotionHelper.attachSpringPress(binding.btnAccountStatusSignOut);

        String rawOutcome = getIntent().getStringExtra(EXTRA_OUTCOME);
        String rawRole = getIntent().getStringExtra(EXTRA_PORTAL_ROLE);
        String msg = getIntent().getStringExtra(EXTRA_MESSAGE);

        AuthResolution.Outcome outcome = AuthResolution.Outcome.ROLE_DENIED;
        if (rawOutcome != null) {
            try { outcome = AuthResolution.Outcome.valueOf(rawOutcome); } catch (IllegalArgumentException ignored) {}
        }

        PortalRole role = PortalRole.CUSTOMER;
        if (rawRole != null) {
            try { role = PortalRole.valueOf(rawRole); } catch (IllegalArgumentException ignored) {}
        }

        configureUi(outcome, role, msg);

        binding.btnAccountStatusSignOut.setOnClickListener(v -> {
            AuthSessionManager.getInstance(this).signOut(false);
            NavigationCoordinator.routeToWelcome(this);
        });
    }

    private void configureUi(AuthResolution.Outcome outcome, PortalRole role, String msg) {
        switch (outcome) {
            case PENDING_APPROVAL:
                binding.tvAccountStatusBadge.setText("UNDER REVIEW");
                binding.tvAccountStatusTitle.setText(role == PortalRole.PHARMACY
                        ? "Pharmacy Application Pending"
                        : "Rider KYC Verification Pending");
                binding.tvAccountStatusBody.setText(msg != null && !msg.isEmpty()
                        ? msg
                        : "Your account is verified, and our operations team is reviewing your documents. Submit KYC docs or tap below after Admin approval.");
                binding.btnAccountStatusPrimary.setText("Submit KYC Docs / Check Status");
                binding.btnAccountStatusPrimary.setOnClickListener(v -> {
                    AuthSessionManager auth = AuthSessionManager.getInstance(this);
                    if (auth.getOnboardingOrActiveSession() != null) {
                        binding.btnAccountStatusPrimary.setEnabled(false);
                        binding.btnAccountStatusPrimary.setText("Checking Approval...");
                        auth.refreshActiveSession(role, new AuthSessionManager.DetailedAuthCallback() {
                            @Override
                            public void onResolved(@NonNull AuthResolution resolution) {
                                binding.btnAccountStatusPrimary.setEnabled(true);
                                binding.btnAccountStatusPrimary.setText("Submit KYC Docs / Check Status");
                                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED) {
                                    NavigationCoordinator.routeForResolution(AccountStatusActivity.this, resolution);
                                } else {
                                    openOnboarding(role);
                                }
                            }

                            @Override
                            public void onError(@NonNull String message) {
                                binding.btnAccountStatusPrimary.setEnabled(true);
                                binding.btnAccountStatusPrimary.setText("Submit KYC Docs / Check Status");
                                openOnboarding(role);
                            }
                        });
                    } else {
                        openOnboarding(role);
                    }
                });
                break;

            case ACTION_REQUIRED:
                binding.tvAccountStatusBadge.setText("ACTION REQUIRED");
                binding.tvAccountStatusTitle.setText("Document Update Needed");
                binding.tvAccountStatusBody.setText(msg != null && !msg.isEmpty()
                        ? msg
                        : "Please update or resubmit your verification documents to continue.");
                binding.btnAccountStatusPrimary.setText("Update Documents");
                binding.btnAccountStatusPrimary.setOnClickListener(v -> openOnboarding(role));
                break;

            case SUSPENDED_OR_RESTRICTED:
                binding.tvAccountStatusBadge.setText("ACCOUNT RESTRICTED");
                binding.tvAccountStatusTitle.setText("Account Access Suspended");
                binding.tvAccountStatusBody.setText(msg != null && !msg.isEmpty()
                        ? msg
                        : "Your account is temporarily restricted. Contact GetMediBD Support for assistance.");
                binding.btnAccountStatusPrimary.setText("Return to Welcome");
                binding.btnAccountStatusPrimary.setOnClickListener(v -> NavigationCoordinator.routeToWelcome(this));
                break;

            case ROLE_DENIED:
            default:
                binding.tvAccountStatusBadge.setText("ACCESS DENIED");
                binding.tvAccountStatusTitle.setText("Wrong portal sign-in");
                binding.tvAccountStatusBody.setText(msg != null && !msg.isEmpty()
                        ? msg
                        : "This account is not registered for " + role.getDisplayName()
                                + " sign-in. Please use the correct portal.");
                binding.btnAccountStatusPrimary.setText("Back to Sign In");
                binding.btnAccountStatusPrimary.setOnClickListener(v -> {
                    NavigationCoordinator.routeToRoleLogin(this, role, true);
                });
                break;
        }
    }

    private void openOnboarding(PortalRole role) {
        Class<?> target = role == PortalRole.RIDER
                ? RiderOnboardingActivity.class
                : PharmacyOnboardingActivity.class;
        startActivity(new Intent(this, target));
    }
}
