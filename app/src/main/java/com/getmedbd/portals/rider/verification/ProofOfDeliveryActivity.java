package com.getmedbd.portals.rider.verification;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.db.models.Delivery;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.portals.rider.data.RiderRepository;

/**
 * Proof of Delivery (POD) Activity
 * Handles customer OTP verification, parcel photo proof, and Cash on Delivery (COD) acknowledgment
 * Responsible: Jhuma (252-15-713)
 */
public class ProofOfDeliveryActivity extends BaseActivity {

    @Override
    protected PortalRole requiredPortalRole() {
        return PortalRole.RIDER;
    }

    private TextView tvOrderId, tvCustomerInfo, tvCodAmount;
    private EditText etDeliveryOtp;
    private ImageView ivProofPreview;
    private Button btnTakePhoto;
    private LinearLayout layoutCod;
    private CheckBox cbCodCollected;
    private Button btnConfirmDelivery, btnCancelPod;

    private boolean isPhotoCaptured = false;
    private Uri selectedProofUri = null;
    private Delivery activeDelivery;

    private final ActivityResultLauncher<String> pickProofLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedProofUri = uri;
                    isPhotoCaptured = true;
                    ivProofPreview.setImageURI(uri);
                    btnTakePhoto.setText("Proof Selected ✔");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        setContentView(R.layout.activity_proof_of_delivery);

        activeDelivery = RiderRepository.getInstance().getActiveDelivery();
        if (activeDelivery == null) {
            Toast.makeText(this, "No active delivery found to complete.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        bindDeliveryData();
    }

    private void initViews() {
        tvOrderId = findViewById(R.id.tv_pod_order_id);
        tvCustomerInfo = findViewById(R.id.tv_pod_customer_info);
        tvCodAmount = findViewById(R.id.tv_pod_cod_amount);
        etDeliveryOtp = findViewById(R.id.et_delivery_otp);
        ivProofPreview = findViewById(R.id.iv_proof_preview);
        btnTakePhoto = findViewById(R.id.btn_take_photo);
        layoutCod = findViewById(R.id.layout_cod_verification);
        cbCodCollected = findViewById(R.id.cb_cod_collected);
        btnConfirmDelivery = findViewById(R.id.btn_confirm_delivery);
        btnCancelPod = findViewById(R.id.btn_cancel_pod);

        btnTakePhoto.setOnClickListener(v -> {
            if (AppRuntimeConfig.isProductionMode()) {
                pickProofLauncher.launch("image/*");
            } else {
                isPhotoCaptured = true;
                ivProofPreview.setImageResource(R.drawable.ic_check);
                btnTakePhoto.setText("Photo Verified ✔");
                btnTakePhoto.setEnabled(false);
                Toast.makeText(this, "Parcel drop-off photo captured (Demo)", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancelPod.setOnClickListener(v -> finish());

        btnConfirmDelivery.setOnClickListener(v -> attemptDeliveryCompletion());
    }

    private void bindDeliveryData() {
        tvOrderId.setText("Order #" + activeDelivery.getOrderId());
        tvCustomerInfo.setText("Customer: " + activeDelivery.getCustomerName() + "\nAddress: " + activeDelivery.getCustomerAddress());

        if (activeDelivery.isCod()) {
            layoutCod.setVisibility(View.VISIBLE);
            tvCodAmount.setText("Total Cash to Collect: ৳" + String.format("%.2f", activeDelivery.getCodAmount()));
        } else {
            layoutCod.setVisibility(View.GONE);
        }

        if (AppRuntimeConfig.isProductionMode()) {
            etDeliveryOtp.setHint("Ask customer for 4-digit delivery OTP");
        } else {
            etDeliveryOtp.setHint("Demo Hint: " + activeDelivery.getDeliveryOtp());
        }
    }

    private void attemptDeliveryCompletion() {
        String enteredOtp = etDeliveryOtp.getText().toString().trim();

        if (enteredOtp.isEmpty()) {
            etDeliveryOtp.setError("Please enter customer's 4-digit OTP");
            etDeliveryOtp.requestFocus();
            return;
        }

        if (activeDelivery.isCod() && !cbCodCollected.isChecked()) {
            Toast.makeText(this, "Please confirm that you have collected the Cash On Delivery (COD) amount!", Toast.LENGTH_LONG).show();
            return;
        }

        if (AppRuntimeConfig.isProductionMode()) {
            if (selectedProofUri == null) {
                Toast.makeText(this, "Select or capture parcel proof photo before completing delivery.", Toast.LENGTH_LONG).show();
                return;
            }
            btnConfirmDelivery.setEnabled(false);
            btnConfirmDelivery.setText("Uploading Proof...");
            RepositoryProvider.storage(this).uploadPrivateFile(
                    StorageContract.BUCKET_DELIVERY_PROOFS,
                    "pod_" + activeDelivery.getId() + "_" + System.currentTimeMillis() + ".jpg",
                    selectedProofUri,
                    upRes -> {
                        if (upRes.status == ServiceResult.Status.LOADING) return;
                        if (!upRes.isSuccess() || upRes.data == null) {
                            btnConfirmDelivery.setEnabled(true);
                            btnConfirmDelivery.setText("Confirm Delivery");
                            Toast.makeText(this, upRes.errorMessage != null ? upRes.errorMessage : "Proof upload failed", Toast.LENGTH_LONG).show();
                            return;
                        }
                        btnConfirmDelivery.setText("Verifying OTP...");
                        RepositoryProvider.deliveries(this).completeDeliveryAtomic(
                                activeDelivery.getId(), enteredOtp, upRes.data.storagePath,
                                compRes -> {
                                    if (compRes.status == ServiceResult.Status.LOADING) return;
                                    btnConfirmDelivery.setEnabled(true);
                                    btnConfirmDelivery.setText("Confirm Delivery");
                                    if (compRes.isSuccess() && Boolean.TRUE.equals(compRes.data)) {
                                        showSuccessDialog();
                                    } else {
                                        etDeliveryOtp.setError(compRes.errorMessage != null ? compRes.errorMessage : "Invalid OTP or server error");
                                        Toast.makeText(this, compRes.errorMessage != null ? compRes.errorMessage : "Verification failed", Toast.LENGTH_LONG).show();
                                    }
                                });
                    });
            return;
        }

        boolean success = RiderRepository.getInstance().completeDelivery(enteredOtp, isPhotoCaptured ? "demo_photo_uri" : null);

        if (success) {
            showSuccessDialog();
        } else {
            etDeliveryOtp.setError("Incorrect OTP! Please check with customer.");
            Toast.makeText(this, "Invalid Customer OTP. Please ask the customer for the correct code.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showSuccessDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎉 Delivery Completed!");
        builder.setMessage("Order #" + activeDelivery.getOrderId() + " has been successfully delivered!\n\n"
                + "Delivery Fee Earned: +৳" + String.format("%.2f", activeDelivery.getDeliveryFee()) + "\n"
                + (activeDelivery.isCod() ? "COD Collected: ৳" + String.format("%.2f", activeDelivery.getCodAmount()) : "Paid Online"));
        builder.setCancelable(false);
        builder.setPositiveButton("Return to Dashboard", (dialog, which) -> {
            dialog.dismiss();
            finish();
        });
        builder.show();
    }
}
