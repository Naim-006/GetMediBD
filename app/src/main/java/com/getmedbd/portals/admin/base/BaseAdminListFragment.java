package com.getmedbd.portals.admin.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.getmedbd.R;
import com.getmedbd.databinding.FragmentAdminSectionListBinding;

/**
 * Reusable abstract base class for Admin Portal list/management sections.
 * Applies the Template Method pattern over {@link FragmentAdminSectionListBinding}
 * so each concrete module fragment only provides its {@link AdminSection} metadata and data logic.
 */
public abstract class BaseAdminListFragment
        extends BaseAdminFragment<FragmentAdminSectionListBinding> {

    /**
     * Returns the {@link AdminSection} represented by this fragment.
     */
    @NonNull
    protected abstract AdminSection getAdminSection();

    @NonNull
    @Override
    protected final FragmentAdminSectionListBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminSectionListBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminSectionListBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        AdminSection section = getAdminSection();
        binding.tvSectionSubtitle.setText(section.getSubtitleRes());
        binding.rvSectionItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.btnFilter.setOnClickListener(v ->
                showMessage(getString(R.string.admin_empty_subtitle))
        );
        setLoadingState(false);
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(getAdminSection().getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminSectionListBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressSectionLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.emptyStateContainer.setVisibility(View.GONE);
            binding.rvSectionItems.setVisibility(View.GONE);
        } else {
            boolean hasItems = binding.rvSectionItems.getAdapter() != null
                    && binding.rvSectionItems.getAdapter().getItemCount() > 0;
            binding.rvSectionItems.setVisibility(hasItems ? View.VISIBLE : View.GONE);
            binding.emptyStateContainer.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        }
    }
}
