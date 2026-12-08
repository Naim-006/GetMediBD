package com.getmedbd.portals.admin.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewbinding.ViewBinding;

import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.snackbar.Snackbar;

/**
 * Abstract base Fragment for all Admin Portal tab destinations.
 * Handles ViewBinding lifecycle safety, Editorial Sage Glass motion/inset helpers,
 * BDT currency formatting, and loading state hooks.
 *
 * @param <VB> generated ViewBinding type for the fragment's layout
 */
public abstract class BaseAdminFragment<VB extends ViewBinding> extends Fragment {

    @Nullable
    private VB binding;

    /**
     * Inflates the ViewBinding instance for this fragment.
     */
    @NonNull
    protected abstract VB inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    );

    /**
     * Called immediately after the view and ViewBinding are ready for setup.
     */
    protected abstract void onBindingReady(
            @NonNull VB binding,
            @Nullable Bundle savedInstanceState
    );

    /**
     * Returns the localized title for this Admin section.
     */
    @NonNull
    protected abstract String getSectionTitle();

    @Nullable
    @Override
    public final View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = inflateBinding(inflater, container);
        return binding.getRoot();
    }

    @Override
    public final void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding != null) {
            onBindingReady(binding, savedInstanceState);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /**
     * Returns the active ViewBinding instance, or {@code null} outside the view lifecycle.
     */
    @Nullable
    protected final VB getBinding() {
        return binding;
    }

    /**
     * Applies bottom navigation bar insets to scrollable list containers.
     * Top status-bar padding is handled by {@code AdminDashboardActivity}.
     */
    protected void applyBottomListInsets(@NonNull View targetView) {
        GlassMotionHelper.applyBottomNavInsets(targetView, 20);
    }

    /**
     * Attaches Editorial Sage Glass spring press physics and haptic feedback.
     */
    protected void attachGlassPress(@NonNull View view) {
        GlassMotionHelper.attachSpringPress(view);
    }

    /**
     * Formats a BDT monetary amount consistently via {@link CurrencyUtils}.
     */
    @NonNull
    protected String formatCurrency(double amount) {
        return CurrencyUtils.formatBdtExact(amount);
    }

    /**
     * Displays a short status message anchored to the fragment root view.
     */
    protected void showMessage(@NonNull String message) {
        View root = getView();
        if (root != null) {
            Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show();
        }
    }

    /**
     * Hook for subclasses to toggle their loading indicator state.
     */
    protected void setLoadingState(boolean isLoading) {
        // Subclasses override to toggle progress indicators
    }
}
