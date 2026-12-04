package com.getmedbd.portals.admin.dashboard;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.getmedbd.databinding.ItemAdminModuleBinding;
import com.getmedbd.portals.admin.base.AdminModule;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter displaying Admin Portal module cards in a 2-column grid.
 * Delegates click handling to {@link OnModuleClickListener} to keep navigation decoupled.
 */
public class AdminModuleAdapter extends RecyclerView.Adapter<AdminModuleAdapter.ModuleViewHolder> {

    /**
     * Listener interface invoked when an admin selects a module card.
     */
    public interface OnModuleClickListener {
        void onModuleClick(@NonNull AdminModule module);
    }

    private final List<AdminModule> modules;
    private final OnModuleClickListener clickListener;

    public AdminModuleAdapter(
            @NonNull List<AdminModule> modules,
            @NonNull OnModuleClickListener clickListener
    ) {
        this.modules = new ArrayList<>(modules);
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ModuleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminModuleBinding binding = ItemAdminModuleBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ModuleViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ModuleViewHolder holder, int position) {
        holder.bind(modules.get(position));
    }

    @Override
    public int getItemCount() {
        return modules.size();
    }

    final class ModuleViewHolder extends RecyclerView.ViewHolder {

        private final ItemAdminModuleBinding binding;

        ModuleViewHolder(@NonNull ItemAdminModuleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull AdminModule module) {
            Context context = binding.getRoot().getContext();
            binding.ivModuleIcon.setImageResource(module.getIconRes());
            binding.tvModuleTitle.setText(context.getString(module.getTitleRes()));
            binding.tvModuleDescription.setText(context.getString(module.getDescriptionRes()));
            binding.getRoot().setOnClickListener(v -> clickListener.onModuleClick(module));
        }
    }
}
