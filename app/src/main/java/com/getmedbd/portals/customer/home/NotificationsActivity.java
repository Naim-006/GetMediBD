package com.getmedbd.portals.customer.home;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivityNotificationsBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.List;

/**
 * Customer & Cross-Portal Notification Center synced with Supabase notifications.
 */
public class NotificationsActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    private ActivityNotificationsBinding binding;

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
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.notifRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnNotifBack);
        GlassMotionHelper.attachSpringPress(binding.btnNotifMarkAll);
        binding.btnNotifBack.setOnClickListener(v -> finish());

        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        render();

        binding.btnNotifMarkAll.setOnClickListener(v -> {
            for (DemoModels.NotificationItem n : DemoEcosystemRepository.getInstance().getNotifications()) {
                n.read = true;
            }
            com.getmedbd.db.remote.supabase.SupabaseLiveSync.markNotificationRead(this, null);
            render();
        });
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
        List<DemoModels.NotificationItem> list = DemoEcosystemRepository.getInstance().getNotifications();
        float d = getResources().getDisplayMetrics().density;
        binding.rvNotifications.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout card = new LinearLayout(parent.getContext());
                card.setOrientation(LinearLayout.VERTICAL);
                int pad = Math.round(16 * d);
                card.setPadding(pad, pad, pad, pad);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.bottomMargin = Math.round(10 * d);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                DemoModels.NotificationItem n = list.get(pos);
                LinearLayout card = (LinearLayout) holder.itemView;
                card.removeAllViews();
                card.setBackgroundResource(n.read ? R.drawable.bg_glass_card : R.drawable.bg_glass_elevated);

                TextView meta = new TextView(NotificationsActivity.this);
                meta.setText(n.portal + " · " + n.time);
                meta.setTextSize(10f);
                meta.setTextColor(ContextCompat.getColor(NotificationsActivity.this, R.color.gm_soft_sage));

                TextView title = new TextView(NotificationsActivity.this);
                title.setText(n.title);
                title.setTextSize(16f);
                title.setTextColor(ContextCompat.getColor(NotificationsActivity.this, R.color.gm_text_primary));
                title.setPadding(0, Math.round(4 * d), 0, 0);

                TextView body = new TextView(NotificationsActivity.this);
                body.setText(n.body);
                body.setTextSize(12f);
                body.setTextColor(ContextCompat.getColor(NotificationsActivity.this, R.color.gm_text_secondary));
                body.setPadding(0, Math.round(4 * d), 0, 0);

                card.addView(meta);
                card.addView(title);
                card.addView(body);
                card.setOnClickListener(v -> {
                    n.read = true;
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.markNotificationRead(NotificationsActivity.this, n.id);
                    notifyItemChanged(pos);
                });
            }

            @Override
            public int getItemCount() { return list.size(); }
        });
    }
}
