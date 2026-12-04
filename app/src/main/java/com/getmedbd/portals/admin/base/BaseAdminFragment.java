package com.getmedbd.portals.admin.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewbinding.ViewBinding;

import com.google.android.material.snackbar.Snackbar;

/**
 * Abstract base Fragment for all Admin Portal screens.
 * Handles ViewBinding lifecycle safety, host navigation access, loading state hooks,
 * and polymorphic toolbar title synchronization.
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
     * Returns the localized title to display in the host toolbar for this section.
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
    public void onResume() {
        super.onResume();
        AdminHostNavigator navigator = getNavigator();
        if (navigator != null) {
            navigator.updateToolbarTitle(getSectionTitle());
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
     * Returns the host {@link AdminHostNavigator} if attached to a compatible Activity.
     */
    @Nullable
    protected final AdminHostNavigator getNavigator() {
        if (getActivity() instanceof AdminHostNavigator) {
            return (AdminHostNavigator) getActivity();
        }
        return null;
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
