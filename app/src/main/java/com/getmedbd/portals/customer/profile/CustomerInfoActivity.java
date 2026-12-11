package com.getmedbd.portals.customer.profile;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivityCustomerInfoBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Arrays;

/**
 * Customer Help Center, Interactive FAQ Accordion, Contact Support,
 * Report a Problem form, Terms of Service, Privacy Policy & About GetMediBD.
 */
public class CustomerInfoActivity extends BaseActivity {

    private ActivityCustomerInfoBinding binding;
    private String selectedTab = "FAQ";

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected boolean allowGuestAccess() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityCustomerInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.customerInfoRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnInfoBack);
        binding.btnInfoBack.setOnClickListener(v -> finish());

        renderTabs();
        renderContent();
    }

    private void renderTabs() {
        binding.infoTabsRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String t : Arrays.asList("FAQ", "Support", "Report Issue", "Legal & About")) {
            boolean active = t.equals(selectedTab);
            TextView pill = new TextView(this);
            pill.setText(t);
            pill.setTextSize(12f);
            pill.setTextColor(ContextCompat.getColor(this, active ? R.color.gm_pill_primary_text : R.color.gm_text_secondary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(16 * d), Math.round(8 * d), Math.round(16 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                selectedTab = t;
                renderTabs();
                renderContent();
            });
            binding.infoTabsRow.addView(pill);
        }
    }

    private void renderContent() {
        binding.infoContentContainer.removeAllViews();
        if ("FAQ".equals(selectedTab)) {
            addFaqCard("How fast is express medicine delivery across Dhaka?",
                    "Verified partner pharmacies in Mirpur 10, Dhanmondi 27, Gulshan 2, Uttara Sector 7, and Banani dispatch express riders within 25–45 minutes.");
            addFaqCard("How are cold-chain biologics & insulin protected?",
                    "Cold-chain parcels travel inside insulated thermal pouches monitored between 2°C and 8°C with a live rider temperature badge.");
            addFaqCard("How does Prescription Review work?",
                    "Upload a prescription photo in the Rx tab. A licensed PCB-registered pharmacist checks availability and sends a transparent ৳ quotation before checkout.");
            addFaqCard("Which payment options are supported?",
                    "bKash, Nagad, Visa/Mastercard, and Cash on Delivery (COD) are supported across verified partner pharmacies.");
        } else if ("Support".equals(selectedTab)) {
            addInfoBlock("24/7 Dhaka Pharmacist Care Desk",
                    "Hotline: +880 9612-880880\nEmail: care@getmedibd.com\nEmergency Cold-Chain Desk: Gulshan 2 & Mirpur 10 Hubs\nResponse SLA: Under 8 minutes.");
            addInfoBlock("Order & Refund Assistance",
                    "Open any order from My Orders -> Order Details to view your invoice, contact your rider, request a refund, or report damaged packaging.");
        } else if ("Report Issue".equals(selectedTab)) {
            renderReportForm();
        } else {
            addInfoBlock("Terms of Service",
                    "Prescription-only (Rx) medicines require valid Bangladesh Medical & Dental Council (BMDC) prescription verification by a Grade-A PCB pharmacist prior to dispatch.");
            addInfoBlock("Privacy & Clinical Data Notice",
                    "Uploaded prescription images and health queries stay strictly confidential in private encrypted storage accessible only to you, your reviewing pharmacist, and compliance ops.");
            addInfoBlock("About GetMediBD",
                    "GetMediBD Multi-Vendor Healthcare Ecosystem\nFive Integrated Portals: Customer · Pharmacy · Rider · Admin · SuperAdmin.");
        }
    }

    private void addFaqCard(@NonNull String q, @NonNull String a) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_card);
        int p = Math.round(16 * d);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = Math.round(10 * d);
        card.setLayoutParams(lp);

        TextView tvQ = new TextView(this);
        tvQ.setText(q + "  ▾");
        tvQ.setTextSize(14f);
        tvQ.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        TextView tvA = new TextView(this);
        tvA.setText(a);
        tvA.setTextSize(12f);
        tvA.setTextColor(ContextCompat.getColor(this, R.color.gm_text_secondary));
        tvA.setPadding(0, Math.round(8 * d), 0, 0);
        tvA.setVisibility(View.GONE);

        card.addView(tvQ);
        card.addView(tvA);
        card.setOnClickListener(v -> {
            boolean open = tvA.getVisibility() == View.VISIBLE;
            tvA.setVisibility(open ? View.GONE : View.VISIBLE);
            tvQ.setText(q + (open ? "  ▾" : "  ▴"));
        });
        binding.infoContentContainer.addView(card);
    }

    private void addInfoBlock(@NonNull String title, @NonNull String body) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_card);
        int p = Math.round(16 * d);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = Math.round(10 * d);
        card.setLayoutParams(lp);

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextSize(15f);
        tvT.setTextColor(ContextCompat.getColor(this, R.color.gm_soft_sage));

        TextView tvB = new TextView(this);
        tvB.setText(body);
        tvB.setTextSize(12f);
        tvB.setTextColor(ContextCompat.getColor(this, R.color.gm_text_secondary));
        tvB.setPadding(0, Math.round(6 * d), 0, 0);

        card.addView(tvT);
        card.addView(tvB);
        binding.infoContentContainer.addView(card);
    }

    private void renderReportForm() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_elevated);
        int p = Math.round(16 * d);
        card.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText("Report a Problem");
        title.setTextSize(16f);
        title.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

        EditText etOrder = new EditText(this);
        com.getmedbd.ui.components.PortalUiHelper.styleSearchInput(this, etOrder, "Order ID (optional, e.g. GMB-9482)");

        EditText etDetails = new EditText(this);
        com.getmedbd.ui.components.PortalUiHelper.styleSearchInput(this, etDetails, "Describe packaging, delivery delay, or app feedback...");
        etDetails.setSingleLine(false);
        etDetails.setMinLines(4);
        etDetails.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = com.getmedbd.ui.components.PortalUiHelper.dp(this, 10);
        etDetails.setLayoutParams(dlp);

        TextView submit = new TextView(this);
        submit.setText("Submit Support Ticket");
        submit.setTextSize(13f);
        submit.setGravity(android.view.Gravity.CENTER);
        submit.setTextColor(ContextCompat.getColor(this, R.color.gm_pill_primary_text));
        submit.setBackgroundResource(R.drawable.bg_pill_primary);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(46 * d));
        slp.topMargin = Math.round(12 * d);
        submit.setLayoutParams(slp);
        GlassMotionHelper.attachSpringPress(submit);

        submit.setOnClickListener(v -> {
            String details = etDetails.getText().toString().trim();
            if (details.isEmpty()) {
                Toast.makeText(this, "Please describe the issue first", Toast.LENGTH_SHORT).show();
                return;
            }
            submit.setEnabled(false);
            String customerName = DemoEcosystemRepository.getInstance().getCurrentCustomer().getName();
            if (customerName == null || customerName.trim().isEmpty()) customerName = "Customer";
            com.getmedbd.db.demo.DemoModels.DisputeTicket ticket = new com.getmedbd.db.demo.DemoModels.DisputeTicket(
                    "TKT-" + (System.currentTimeMillis() % 1000000L),
                    etOrder.getText().toString().trim(),
                    customerName,
                    "GetMediBD Support",
                    details,
                    0.0,
                    "Normal",
                    "Open",
                    "Just now"
            );
            com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertTicketLive(this, ticket, res -> {
                submit.setEnabled(true);
                if (res.isSuccess()) {
                    etOrder.setText("");
                    etDetails.setText("");
                    Toast.makeText(this, "Support ticket submitted to Admin Ops!", Toast.LENGTH_LONG).show();
                } else if (res.isError()) {
                    Toast.makeText(this, res.errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        card.addView(title);
        card.addView(etOrder);
        card.addView(etDetails);
        card.addView(submit);
        binding.infoContentContainer.addView(card);
    }
}
