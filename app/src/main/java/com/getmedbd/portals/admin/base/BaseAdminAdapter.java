package com.getmedbd.portals.admin.base;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import com.getmedbd.portals.admin.model.BaseAdminRecord;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Reusable generic RecyclerView adapter for {@link BaseAdminRecord} lists.
 * Uses {@link DiffUtil} via {@link ListAdapter} and delegates item clicks to
 * {@link OnAdminItemClickListener}.
 *
 * @param <T>  concrete {@link BaseAdminRecord} type
 * @param <VB> ViewBinding type for each list row
 */
public abstract class BaseAdminAdapter<T extends BaseAdminRecord, VB extends ViewBinding>
        extends ListAdapter<T, BaseAdminAdapter.AdminViewHolder<VB>> {

    /**
     * Generic click listener interface for Admin list items.
     *
     * @param <T> record type
     */
    public interface OnAdminItemClickListener<T> {
        void onItemClick(@NonNull T item);
    }

    @NonNull
    private final OnAdminItemClickListener<T> itemClickListener;

    protected BaseAdminAdapter(@NonNull OnAdminItemClickListener<T> itemClickListener) {
        super(new DiffUtil.ItemCallback<T>() {
            @Override
            public boolean areItemsTheSame(@NonNull T oldItem, @NonNull T newItem) {
                return oldItem.getId().equals(newItem.getId());
            }

            @SuppressLint("DiffUtilEquals")
            @Override
            public boolean areContentsTheSame(@NonNull T oldItem, @NonNull T newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.itemClickListener = itemClickListener;
    }

    /**
     * Inflates the row ViewBinding for a single list item.
     */
    @NonNull
    protected abstract VB inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    );

    /**
     * Binds a record to the row ViewBinding.
     */
    protected abstract void bindItem(@NonNull VB binding, @NonNull T item);

    @NonNull
    @Override
    public final AdminViewHolder<VB> onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        VB binding = inflateBinding(LayoutInflater.from(parent.getContext()), parent);
        GlassMotionHelper.attachSpringPress(binding.getRoot());
        return new AdminViewHolder<>(binding);
    }

    @Override
    public final void onBindViewHolder(@NonNull AdminViewHolder<VB> holder, int position) {
        T item = getItem(position);
        bindItem(holder.binding, item);
        holder.binding.getRoot().setOnClickListener(v -> itemClickListener.onItemClick(item));
    }

    /**
     * Generic ViewHolder wrapping a row {@link ViewBinding}.
     */
    public static final class AdminViewHolder<VB extends ViewBinding>
            extends RecyclerView.ViewHolder {

        @NonNull
        public final VB binding;

        AdminViewHolder(@NonNull VB binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
