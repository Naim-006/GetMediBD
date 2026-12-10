package com.getmedbd.ui.components;

import android.app.Activity;
import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import eightbitlab.com.blurview.BlurView;

/**
 * Floating translucent glass pill navigation bar for the Customer Portal
 * (Home, Explore, Rx Scan, Orders, Profile).
 */
public class FloatingGlassBottomNav extends FrameLayout {

    public enum Tab {
        HOME, EXPLORE, RX, ORDERS, PROFILE
    }

    public interface OnTabSelectedListener {
        void onTabSelected(@NonNull Tab tab);
    }

    private final BlurView blurView;
    private final LinearLayout[] tabs;
    private final ImageView[] icons;
    private final TextView[] labels;
    private Tab activeTab = Tab.HOME;
    private OnTabSelectedListener listener;

    public FloatingGlassBottomNav(@NonNull Context context) {
        this(context, null);
    }

    public FloatingGlassBottomNav(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FloatingGlassBottomNav(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_floating_bottom_nav, this, true);
        blurView = findViewById(R.id.dockBlurView);
        blurView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        blurView.setClipToOutline(true);

        tabs = new LinearLayout[]{
                findViewById(R.id.navTabHome),
                findViewById(R.id.navTabExplore),
                findViewById(R.id.navTabRx),
                findViewById(R.id.navTabOrders),
                findViewById(R.id.navTabProfile)
        };
        icons = new ImageView[]{
                findViewById(R.id.navIconHome),
                findViewById(R.id.navIconExplore),
                findViewById(R.id.navIconRx),
                findViewById(R.id.navIconOrders),
                findViewById(R.id.navIconProfile)
        };
        labels = new TextView[]{
                findViewById(R.id.navLabelHome),
                findViewById(R.id.navLabelExplore),
                findViewById(R.id.navLabelRx),
                findViewById(R.id.navLabelOrders),
                findViewById(R.id.navLabelProfile)
        };

        Tab[] allTabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            final Tab tab = allTabs[i];
            GlassMotionHelper.attachSpringPress(tabs[i]);
            tabs[i].setOnClickListener(v -> {
                setActiveTab(tab);
                if (listener != null) listener.onTabSelected(tab);
            });
        }
        renderActiveState();
    }

    public void attachBlur(@NonNull ViewGroup rootBlurTarget, @Nullable Activity activity) {
        GlassMotionHelper.setupBlur(blurView, rootBlurTarget, activity, 22f);
    }

    public void setOnTabSelectedListener(@Nullable OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setActiveTab(@NonNull Tab tab) {
        if (this.activeTab == tab) return;
        this.activeTab = tab;
        renderActiveState();
    }

    private void renderActiveState() {
        int activeInk = ContextCompat.getColor(getContext(), R.color.gm_dock_active_text);
        int inactiveInk = ContextCompat.getColor(getContext(), R.color.gm_text_secondary);
        Tab[] allTabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            boolean isActive = allTabs[i] == activeTab;
            tabs[i].setBackground(null);
            if (isActive) {
                icons[i].setBackgroundResource(R.drawable.bg_dock_active_pill);
                icons[i].setColorFilter(activeInk);
                labels[i].setTextColor(activeInk);
                GlassMotionHelper.popScale(icons[i]);
            } else {
                icons[i].setBackground(null);
                icons[i].setColorFilter(inactiveInk);
                labels[i].setTextColor(inactiveInk);
            }
        }
    }
}
