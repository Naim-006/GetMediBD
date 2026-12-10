package com.getmedbd.portals.customer.prescription;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityPrescriptionDetailsBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Locale;

/**
 * Prescription Details & Pharmacist Quotation Review Activity.
 */
public class PrescriptionDetailsActivity extends BaseActivity {

    public static final String EXTRA_RX_ID = "extra_rx_id";
    private DemoModels.DemoPrescription rx;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        ActivityPrescriptionDetailsBinding binding = ActivityPrescriptionDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.rxDetailRoot, 6);
        GlassMotionHelper.applyBottomNavInsets(binding.btnRxAddQuotedToCart, 12);
        GlassMotionHelper.attachSpringPress(binding.btnRxDetailBack);
        GlassMotionHelper.attachSpringPress(binding.btnRxAddQuotedToCart);
        binding.btnRxDetailBack.setOnClickListener(v -> finish());

        String id = getIntent().getStringExtra(EXTRA_RX_ID);
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        for (DemoModels.DemoPrescription item : repo.getPrescriptions()) {
            if (item.id.equals(id)) { rx = item; break; }
        }
        if (rx == null && !repo.getPrescriptions().isEmpty()) rx = repo.getPrescriptions().get(0);
        if (rx == null) { finish(); return; }

        binding.tvRxDetailHeader.setText("Rx #" + rx.id);
        binding.tvRxDetailMeta.setText(String.format(Locale.US,
                "Status: %s\nPhysician: %s (%s)\nHospital: %s\nPharmacy: %s\nOCR Confidence (Demo): %d%%%s",
                rx.status, rx.doctorName, rx.bmdcReg, rx.hospital, rx.pharmacyName, rx.ocrConfidence,
                (rx.clinicalNotes != null && !rx.clinicalNotes.isEmpty()) ? "\nPharmacist Note: " + rx.clinicalNotes : ""));

        float d = getResources().getDisplayMetrics().density;
        for (DemoModels.DetectedLine line : rx.lines) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            int p = Math.round(14 * d);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(8 * d);
            card.setLayoutParams(lp);

            TextView title = new TextView(this);
            title.setText(line.quantity + "× " + line.name + " · " + CurrencyUtils.formatBdt(line.quotedPrice));
            title.setTextSize(14f);
            title.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));

            TextView sub = new TextView(this);
            sub.setText(line.dosage);
            sub.setTextSize(12f);
            sub.setTextColor(ContextCompat.getColor(this, R.color.gm_text_secondary));
            card.addView(title);
            card.addView(sub);
            binding.rxDetailLinesList.addView(card);
        }

        binding.btnRxAddQuotedToCart.setOnClickListener(v -> {
            for (DemoModels.DetectedLine line : rx.lines) {
                Medicine med = repo.getMedicineById(line.medicineId);
                if (med != null) {
                    String pk = !med.getPacks().isEmpty() ? med.getPacks().get(0).getLabel() : "Standard Pack";
                    repo.addToCart(med, rx.pharmacyId, pk, line.quotedPrice, line.quantity);
                }
            }
            Toast.makeText(this, "Quoted medicines added to cart!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
