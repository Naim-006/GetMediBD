package com.getmedbd.ui.components;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import com.getmedbd.R;
import java.util.List;

/**
 * Shared frosted UI builder ensuring commercial-grade proportions, tabular KPIs,
 * weighted header+badge rows, and rounded glass inputs across Pharmacy, Admin & SuperAdmin consoles.
 */
public final class PortalUiHelper {

    public interface OnFilterSelected {
        void onSelected(@NonNull String filter);
    }

    private PortalUiHelper() {}

    public static int dp(@NonNull Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    @NonNull
    public static ScrollView createScrollRoot(@NonNull Context ctx, @NonNull LinearLayout outContent) {
        ScrollView scroll = new ScrollView(ctx);
        scroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        outContent.setOrientation(LinearLayout.VERTICAL);
        int h = dp(ctx, 16);
        outContent.setPadding(h, dp(ctx, 8), h, dp(ctx, 32));
        scroll.addView(outContent, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    @NonNull
    public static TextView eyebrow(@NonNull Context ctx, @NonNull String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setLetterSpacing(0.02f);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.gm_soft_sage));
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_semibold));
        return tv;
    }

    @NonNull
    public static TextView serifTitle(@NonNull Context ctx, @NonNull String text, float sizeSp) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(Math.min(22f, sizeSp));
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.gm_text_primary));
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_bold));
        return tv;
    }

    @NonNull
    public static TextView body(@NonNull Context ctx, @NonNull String text, boolean secondary) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setLineSpacing(dp(ctx, 3), 1.0f);
        tv.setTextColor(ContextCompat.getColor(ctx, secondary ? R.color.gm_text_secondary : R.color.gm_text_primary));
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope));
        return tv;
    }

    @NonNull
    public static TextView cardTitle(@NonNull Context ctx, @NonNull String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(15f);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.gm_text_primary));
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_bold));
        return tv;
    }

    @NonNull
    public static LinearLayout glassCard(@NonNull Context ctx, boolean elevated) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(elevated ? R.drawable.bg_glass_elevated : R.drawable.bg_glass_card);
        int p = dp(ctx, 16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        GlassMotionHelper.animateEntrance(card, 0);
        return card;
    }

    @NonNull
    public static void styleSearchInput(@NonNull Context ctx, @NonNull EditText et, @NonNull String hint) {
        et.setHint(hint);
        et.setTextSize(13f);
        et.setSingleLine(true);
        et.setBackgroundResource(R.drawable.bg_glass_subtle);
        et.setTextColor(ContextCompat.getColor(ctx, R.color.gm_text_primary));
        et.setHintTextColor(ContextCompat.getColor(ctx, R.color.gm_text_muted));
        et.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope));
        int h = dp(ctx, 14);
        int v = dp(ctx, 11);
        et.setPadding(h, v, h, v);
    }

    @NonNull
    public static LinearLayout kpiRow(@NonNull Context ctx, @NonNull String[] labels, @NonNull String[] values) {
        int[] defaultIcons = {
                R.drawable.ic_gm_orders,
                R.drawable.ic_gm_wallet,
                R.drawable.ic_gm_shield_check,
                R.drawable.ic_gm_layers
        };
        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clpRoot = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clpRoot.bottomMargin = dp(ctx, 10);
        container.setLayoutParams(clpRoot);

        int cols = labels.length >= 4 ? 2 : Math.max(1, labels.length);
        for (int start = 0; start < labels.length; start += cols) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (start + cols < labels.length) rlp.bottomMargin = dp(ctx, 8);
            row.setLayoutParams(rlp);

            for (int c = 0; c < cols; c++) {
                int i = start + c;
                if (i >= labels.length) break;

                LinearLayout cell = new LinearLayout(ctx);
                cell.setOrientation(LinearLayout.HORIZONTAL);
                cell.setGravity(Gravity.CENTER_VERTICAL);
                cell.setBackgroundResource(R.drawable.bg_glass_card);
                int p = dp(ctx, 13);
                cell.setPadding(p, p, p, p);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c < cols - 1) clp.setMarginEnd(dp(ctx, 8));
                cell.setLayoutParams(clp);

                android.widget.FrameLayout iconWrap = new android.widget.FrameLayout(ctx);
                int wsz = dp(ctx, 34);
                LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(wsz, wsz);
                wlp.setMarginEnd(dp(ctx, 10));
                iconWrap.setLayoutParams(wlp);
                iconWrap.setBackgroundResource(R.drawable.bg_badge_accent);

                android.widget.ImageView iv = new android.widget.ImageView(ctx);
                int isz = dp(ctx, 16);
                iv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
                iv.setImageResource(defaultIcons[i % defaultIcons.length]);
                iv.setColorFilter(ContextCompat.getColor(ctx, R.color.gm_accent_badge_text));
                iconWrap.addView(iv);

                LinearLayout textCol = new LinearLayout(ctx);
                textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView val = new TextView(ctx);
                val.setText(values[i]);
                val.setTextSize(16.5f);
                val.setFontFeatureSettings("tnum");
                val.setMaxLines(1);
                val.setTextColor(ContextCompat.getColor(ctx, R.color.gm_text_primary));
                val.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_bold));

                TextView lbl = new TextView(ctx);
                lbl.setText(labels[i]);
                lbl.setTextSize(10.5f);
                lbl.setMaxLines(1);
                lbl.setTextColor(ContextCompat.getColor(ctx, R.color.gm_text_secondary));
                lbl.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_semibold));

                textCol.addView(val);
                textCol.addView(lbl);
                cell.addView(iconWrap);
                cell.addView(textCol);
                row.addView(cell);
            }
            container.addView(row);
        }
        return container;
    }

    @NonNull
    public static TextView statusBadge(@NonNull Context ctx, @NonNull String text, @NonNull String tone) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(10f);
        tv.setMaxLines(1);
        tv.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_semibold));
        tv.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        int bg = R.drawable.bg_badge_accent;
        int fg = R.color.gm_accent_badge_text;
        if ("warn".equals(tone)) {
            bg = R.drawable.bg_badge_warn;
            fg = R.color.gm_warning;
        } else if ("error".equals(tone)) {
            bg = R.drawable.bg_badge_error;
            fg = R.color.gm_error;
        } else if ("cold".equals(tone)) {
            bg = R.drawable.bg_badge_cold;
            fg = R.color.gm_cold_chain;
        }
        tv.setBackgroundResource(bg);
        tv.setTextColor(ContextCompat.getColor(ctx, fg));
        return tv;
    }

    @NonNull
    public static TextView pillButton(@NonNull Context ctx, @NonNull String text, boolean primary, @Nullable View.OnClickListener onClick) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextSize(12f);
        btn.setGravity(Gravity.CENTER);
        btn.setMaxLines(1);
        btn.setMinHeight(dp(ctx, 36));
        btn.setTypeface(ResourcesCompat.getFont(ctx, R.font.manrope_semibold));
        btn.setBackgroundResource(primary ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
        btn.setTextColor(ContextCompat.getColor(ctx, primary ? R.color.gm_pill_primary_text : R.color.gm_text_primary));
        btn.setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), dp(ctx, 8));
        GlassMotionHelper.attachSpringPress(btn);
        if (onClick != null) btn.setOnClickListener(onClick);
        return btn;
    }

    @NonNull
    public static HorizontalScrollView filterRow(@NonNull Context ctx, @NonNull List<String> options, @NonNull String selected, @NonNull OnFilterSelected listener) {
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(ctx, 12);
        hsv.setLayoutParams(hlp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String opt : options) {
            boolean active = opt.equals(selected);
            TextView pill = pillButton(ctx, opt, active, v -> listener.onSelected(opt));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(ctx, 8));
            pill.setLayoutParams(lp);
            row.addView(pill);
        }
        hsv.addView(row);
        return hsv;
    }

    /**
     * Automatically weights a leading title/body view when paired with a trailing badge/button
     * so long text wraps gracefully without clipping trailing status pills.
     */
    @NonNull
    public static LinearLayout horizontalWrapRow(@NonNull Context ctx, @NonNull View... views) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(ctx, 8);
        row.setLayoutParams(rlp);

        boolean pairWithLabel = views.length == 2 && views[0] instanceof TextView && views[0].getBackground() == null;
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams lp;
            if (pairWithLabel && i == 0) {
                lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            } else {
                lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            if (i < views.length - 1) lp.setMarginEnd(dp(ctx, 8));
            views[i].setLayoutParams(lp);
            row.addView(views[i]);
        }
        return row;
    }

    public interface OnDockTabSelected {
        void onSelected(int index);
    }

    public static void renderBottomDock(
            @NonNull Context ctx,
            @NonNull LinearLayout dockRow,
            @NonNull String[] labels,
            @NonNull int[] icons,
            int selectedIdx,
            @NonNull OnDockTabSelected listener
    ) {
        dockRow.removeAllViews();
        int activeInk = ContextCompat.getColor(ctx, R.color.gm_dock_active_text);
        int inactiveInk = ContextCompat.getColor(ctx, R.color.gm_text_secondary);

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = (i == selectedIdx);

            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));

            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            item.setLayoutParams(ilp);

            android.widget.ImageView iv = new android.widget.ImageView(ctx);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 48), dp(ctx, 30)));
            iv.setPadding(dp(ctx, 13), dp(ctx, 5), dp(ctx, 13), dp(ctx, 5));
            iv.setImageResource(icons[i]);
            iv.setColorFilter(active ? activeInk : inactiveInk);
            if (active) {
                iv.setBackgroundResource(R.drawable.bg_dock_active_pill);
                GlassMotionHelper.popScale(iv);
            }

            TextView tv = new TextView(ctx);
            tv.setText(labels[i]);
            tv.setTextSize(10f);
            tv.setMaxLines(1);
            tv.setGravity(Gravity.CENTER);
            tv.setTypeface(ResourcesCompat.getFont(ctx, active ? R.font.manrope_bold : R.font.manrope_medium));
            tv.setTextColor(active ? activeInk : inactiveInk);
            tv.setPadding(0, dp(ctx, 3), 0, 0);

            item.addView(iv);
            item.addView(tv);
            GlassMotionHelper.attachSpringPress(item);
            item.setOnClickListener(v -> listener.onSelected(idx));
            dockRow.addView(item);
        }
    }

    public static final class DrawerItem {
        public final int iconRes;
        @NonNull public final String label;
        public final boolean active;
        @NonNull public final Runnable onClick;

        public DrawerItem(int iconRes, @NonNull String label, boolean active, @NonNull Runnable onClick) {
            this.iconRes = iconRes;
            this.label = label;
            this.active = active;
            this.onClick = onClick;
        }
    }

    public static void renderDrawerContent(
            @NonNull Context ctx,
            @NonNull LinearLayout container,
            @NonNull String portalBadge,
            @NonNull String actorName,
            @NonNull String actorMeta,
            @NonNull List<DrawerItem> items,
            @NonNull Runnable onToggleTheme,
            @NonNull Runnable onSignOut
    ) {
        container.removeAllViews();
        container.setPadding(dp(ctx, 18), dp(ctx, 36), dp(ctx, 18), dp(ctx, 24));

        container.addView(eyebrow(ctx, portalBadge));
        TextView title = serifTitle(ctx, actorName, 20f);
        title.setPadding(0, dp(ctx, 4), 0, dp(ctx, 2));
        container.addView(title);
        container.addView(body(ctx, actorMeta, true));

        View topDiv = new View(ctx);
        LinearLayout.LayoutParams tdl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        tdl.topMargin = dp(ctx, 14);
        tdl.bottomMargin = dp(ctx, 14);
        topDiv.setLayoutParams(tdl);
        topDiv.setBackgroundColor(ContextCompat.getColor(ctx, R.color.gm_divider));
        container.addView(topDiv);

        int activeInk = ContextCompat.getColor(ctx, R.color.gm_accent_primary);
        int normalInk = ContextCompat.getColor(ctx, R.color.gm_text_primary);
        for (DrawerItem di : items) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(di.active ? R.drawable.bg_glass_elevated : R.drawable.bg_glass_subtle);
            row.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(ctx, 8);
            row.setLayoutParams(rlp);

            android.widget.ImageView iv = new android.widget.ImageView(ctx);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18)));
            iv.setImageResource(di.iconRes);
            iv.setColorFilter(di.active ? activeInk : normalInk);

            TextView tv = new TextView(ctx);
            tv.setText(di.label);
            tv.setTextSize(13.5f);
            tv.setTextColor(di.active ? activeInk : normalInk);
            tv.setTypeface(ResourcesCompat.getFont(ctx, di.active ? R.font.manrope_bold : R.font.manrope_semibold));
            LinearLayout.LayoutParams tvp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvp.setMarginStart(dp(ctx, 12));
            tv.setLayoutParams(tvp);

            row.addView(iv);
            row.addView(tv);
            GlassMotionHelper.attachSpringPress(row);
            row.setOnClickListener(v -> di.onClick.run());
            container.addView(row);
        }

        View botDiv = new View(ctx);
        LinearLayout.LayoutParams bdl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        bdl.topMargin = dp(ctx, 8);
        bdl.bottomMargin = dp(ctx, 12);
        botDiv.setLayoutParams(bdl);
        botDiv.setBackgroundColor(ContextCompat.getColor(ctx, R.color.gm_divider));
        container.addView(botDiv);

        boolean dark = com.getmedbd.core.theme.ThemeManager.isDarkBotanical(ctx);
        container.addView(horizontalWrapRow(ctx,
                pillButton(ctx, dark ? "Light Mode" : "Dark Mode", false, v -> onToggleTheme.run()),
                pillButton(ctx, ctx.getString(R.string.logout), true, v -> onSignOut.run())));
    }
}
