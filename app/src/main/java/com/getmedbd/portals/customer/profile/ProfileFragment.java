package com.getmedbd.portals.customer.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.getmedbd.R;
import com.getmedbd.adb.auth.LoginActivity;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.databinding.FragmentProfileBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.User;
import com.getmedbd.portals.customer.addresses.AddressActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.portals.customer.reviews.ReviewsFragment;
import com.getmedbd.portals.customer.wishlist.WishlistFragment;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Complete Customer Account Dashboard: Identity/Guest profile edit, Dhaka addresses,
 * wishlist, Rx & orders links, preferences, Dark/Light toggle, Care Center, and Logout.
 */
public class ProfileFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentProfileBinding binding;
    private boolean notifOrders = true;
    private boolean notifRxQuotes = true;
    private boolean notifColdChain = true;
    private boolean notifPromos = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.profileRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.cardThemeSwitch);
        GlassMotionHelper.attachSpringPress(binding.btnEditProfile);
        GlassMotionHelper.attachSpringPress(binding.btnCustomerLogout);

        binding.btnEditProfile.setOnClickListener(v -> {
            if (DemoEcosystemRepository.getInstance().isGuestMode()) {
                Intent i = new Intent(requireContext(), LoginActivity.class);
                startActivity(i);
            } else {
                showEditProfileDialog();
            }
        });

        binding.cardThemeSwitch.setOnClickListener(v -> ThemeManager.toggleTheme(requireContext()));
        binding.statAddresses.setOnClickListener(v -> startActivity(new Intent(requireContext(), AddressActivity.class)));
        binding.statWishlist.setOnClickListener(v -> openInMain(new WishlistFragment()));
        binding.statOrders.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTab(FloatingGlassBottomNav.Tab.ORDERS);
            }
        });

        binding.btnCustomerLogout.setOnClickListener(v -> confirmLogout());
        renderProfile();
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        renderProfile();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (binding != null) renderProfile();
    }

    private void renderProfile() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        User u = repo.getCurrentCustomer();
        boolean guest = repo.isGuestMode();

        binding.tvProfileInitials.setText(guest ? "GB" : u.getInitials());
        binding.tvProfileName.setText(guest ? "Guest Browser" : u.getName());
        binding.tvProfileContact.setText(guest
                ? "Browsing Dhaka pharmacies · Tap Sign In to save profile"
                : u.getPhone() + " · " + repo.getSelectedArea());
        binding.btnEditProfile.setText(guest ? "Sign In" : "Edit");

        binding.tvStatAddressCount.setText(String.valueOf(repo.getAddresses().size()));
        binding.tvStatWishlistCount.setText(String.valueOf(repo.getWishlistMedicines().size()));
        binding.tvStatOrderCount.setText(String.valueOf(repo.getOrders().size()));

        boolean dark = ThemeManager.isDarkBotanical(requireContext());
        binding.tvProfileThemeMode.setText(dark
                ? "Dark Botanical Glass (Active)"
                : "Editorial Sage Light (Active)");

        binding.btnCustomerLogout.setText(guest ? "Exit Guest Mode to Sign In" : "Log Out of Customer Account");
        renderMenu(repo);
    }

    private LinearLayout currentSectionCard;

    private void renderMenu(@NonNull DemoEcosystemRepository repo) {
        binding.profileMenuContainer.removeAllViews();

        addSectionHeader("CARE & ORDERS");
        addMenuRow(R.drawable.ic_gm_pin, "Saved Addresses", repo.getAddresses().size() + " saved drop-off points",
                v -> startActivity(new Intent(requireContext(), AddressActivity.class)));
        addMenuRow(R.drawable.ic_gm_heart, "Wishlist & Recently Viewed", repo.getWishlistMedicines().size() + " saved · " + repo.getRecentlyViewedMedicines().size() + " recent",
                v -> openInMain(new WishlistFragment()));
        addMenuRow(R.drawable.ic_gm_scan, "Prescriptions & Quotes", repo.getPrescriptions().size() + " prescriptions uploaded",
                v -> {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).openTab(FloatingGlassBottomNav.Tab.RX);
                    }
                });
        addMenuRow(R.drawable.ic_gm_star, "Reviews & Ratings", repo.getReviews().size() + " reviews",
                v -> openInMain(new ReviewsFragment()));

        addSectionHeader("PREFERENCES");
        addMenuRow(R.drawable.ic_gm_shield_check, "Login & Security", "Email, phone verification & password",
                v -> startActivity(new Intent(requireContext(), com.getmedbd.adb.auth.SecuritySettingsActivity.class)));
        addMenuRow(R.drawable.ic_gm_wallet, "Payment Method", repo.getPreferredPayment(),
                v -> showPaymentPreferenceDialog());
        addMenuRow(R.drawable.ic_gm_bell, "Notification Alerts", notifSummary(),
                v -> showNotificationPreferencesDialog());
        addMenuRow(R.drawable.ic_gm_layers, "Language", repo.getPreferredLanguage(),
                v -> showLanguageDialog());

        addSectionHeader("SUPPORT & LEGAL");
        addMenuRow(R.drawable.ic_gm_shield_check, "Help Center & Terms", "24/7 Care Desk · Terms · Privacy",
                v -> startActivity(new Intent(requireContext(), CustomerInfoActivity.class)));
    }

    private void addSectionHeader(@NonNull String title) {
        float d = getResources().getDisplayMetrics().density;
        TextView hdr = new TextView(requireContext());
        hdr.setText(title);
        hdr.setTextSize(10.5f);
        hdr.setLetterSpacing(0.06f);
        hdr.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_sans_semibold));
        hdr.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_muted));
        hdr.setPadding(Math.round(4 * d), Math.round(14 * d), 0, Math.round(6 * d));
        binding.profileMenuContainer.addView(hdr);

        currentSectionCard = new LinearLayout(requireContext());
        currentSectionCard.setOrientation(LinearLayout.VERTICAL);
        currentSectionCard.setBackgroundResource(R.drawable.bg_glass_card);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        currentSectionCard.setLayoutParams(clp);
        binding.profileMenuContainer.addView(currentSectionCard);
    }

    private String notifSummary() {
        int active = (notifOrders ? 1 : 0) + (notifRxQuotes ? 1 : 0) + (notifColdChain ? 1 : 0) + (notifPromos ? 1 : 0);
        return active + " of 4 channels enabled";
    }

    private void openInMain(@NonNull Fragment fragment) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openDestinationFragment(fragment);
        }
    }

    private void addMenuRow(@DrawableRes int iconRes, @NonNull String title, @NonNull String subtitle, @NonNull View.OnClickListener click) {
        float d = getResources().getDisplayMetrics().density;
        if (currentSectionCard.getChildCount() > 0) {
            View divider = new View(requireContext());
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(d)));
            dlp.setMarginStart(Math.round(48 * d));
            divider.setLayoutParams(dlp);
            divider.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.gm_divider));
            currentSectionCard.addView(divider);
        }

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int ph = Math.round(14 * d);
        int pv = Math.round(13 * d);
        row.setPadding(ph, pv, ph, pv);

        android.widget.FrameLayout iconWrap = new android.widget.FrameLayout(requireContext());
        int wsz = Math.round(34 * d);
        iconWrap.setLayoutParams(new LinearLayout.LayoutParams(wsz, wsz));
        iconWrap.setBackgroundResource(R.drawable.bg_badge_accent);

        ImageView icon = new ImageView(requireContext());
        int sz = Math.round(17 * d);
        android.widget.FrameLayout.LayoutParams ilp = new android.widget.FrameLayout.LayoutParams(sz, sz, android.view.Gravity.CENTER);
        icon.setLayoutParams(ilp);
        icon.setImageResource(iconRes);
        icon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.gm_accent_badge_text));
        iconWrap.addView(icon);

        LinearLayout textCol = new LinearLayout(requireContext());
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Math.round(12 * d));
        textCol.setLayoutParams(tlp);

        TextView tvT = new TextView(requireContext());
        tvT.setText(title);
        tvT.setTextSize(14f);
        tvT.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_sans_semibold));
        tvT.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));

        TextView tvS = new TextView(requireContext());
        tvS.setText(subtitle);
        tvS.setTextSize(11.5f);
        tvS.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));

        textCol.addView(tvT);
        textCol.addView(tvS);

        ImageView chev = new ImageView(requireContext());
        int csz = Math.round(16 * d);
        chev.setLayoutParams(new LinearLayout.LayoutParams(csz, csz));
        chev.setImageResource(R.drawable.ic_gm_chevron_right);
        chev.setColorFilter(ContextCompat.getColor(requireContext(), R.color.gm_text_muted));

        row.addView(iconWrap);
        row.addView(textCol);
        row.addView(chev);
        GlassMotionHelper.attachSpringPress(row);
        row.setOnClickListener(click);
        currentSectionCard.addView(row);
    }

    private void showEditProfileDialog() {
        User u = DemoEcosystemRepository.getInstance().getCurrentCustomer();
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(18 * d);
        box.setPadding(p, p, p, Math.round(8 * d));

        EditText etName = new EditText(requireContext());
        etName.setHint("Full Name");
        etName.setText(u.getName());

        EditText etPhone = new EditText(requireContext());
        etPhone.setHint("Mobile (+880)");
        etPhone.setText(u.getPhone());

        EditText etEmail = new EditText(requireContext());
        etEmail.setHint("Email Address");
        etEmail.setText(u.getEmail() != null ? u.getEmail() : "naim@getmedibd.com");

        box.addView(etName);
        box.addView(etPhone);
        box.addView(etEmail);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Customer Profile")
                .setView(box)
                .setPositiveButton("Save Changes", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String email = etEmail.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    u.setName(name);
                    if (!phone.isEmpty()) u.setPhone(phone);
                    if (!email.isEmpty()) u.setEmail(email);
                    DemoEcosystemRepository.getInstance().notifyExternalChange();
                    Toast.makeText(requireContext(), "Profile updated (Demo)", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPaymentPreferenceDialog() {
        final String[] options = {"bKash", "Nagad", "Visa / Mastercard", "Cash on Delivery (COD)"};
        String current = DemoEcosystemRepository.getInstance().getPreferredPayment();
        int idx = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(current)) idx = i;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Default Payment Method")
                .setSingleChoiceItems(options, idx, (dialog, which) -> {
                    DemoEcosystemRepository.getInstance().setPreferredPayment(options[which]);
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Preferred payment: " + options[which], Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showNotificationPreferencesDialog() {
        final String[] labels = {
                "Order Status & Rider Dispatch",
                "Pharmacist Rx Quote Alerts",
                "Cold-Chain Temperature Alerts (2°C–8°C)",
                "Dhaka Pharmacy Promotions"
        };
        final boolean[] checked = {notifOrders, notifRxQuotes, notifColdChain, notifPromos};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Notification Preferences")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Save", (dialog, which) -> {
                    notifOrders = checked[0];
                    notifRxQuotes = checked[1];
                    notifColdChain = checked[2];
                    notifPromos = checked[3];
                    renderProfile();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showLanguageDialog() {
        final String[] langs = {"English", "বাংলা (Bangla Label Preview)"};
        int idx = DemoEcosystemRepository.getInstance().getPreferredLanguage().startsWith("বাংলা") ? 1 : 0;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Language Preference")
                .setSingleChoiceItems(langs, idx, (dialog, which) -> {
                    DemoEcosystemRepository.getInstance().setPreferredLanguage(langs[which]);
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Language set to " + langs[which], Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out of GetMediBD?")
                .setMessage("Your active session will be cleared and returned to Role Selection.")
                .setPositiveButton("Log Out", (dialog, which) -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(requireContext());
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
