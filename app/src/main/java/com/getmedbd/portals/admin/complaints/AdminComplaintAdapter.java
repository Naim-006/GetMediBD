package com.getmedbd.portals.admin.complaints;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ItemAdminComplaintBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.TicketPriority;
import com.getmedbd.portals.admin.model.TicketStatus;
import com.getmedbd.portals.admin.model.TicketType;

/**
 * RecyclerView adapter for {@link AdminComplaintRecord} items in Complaints &amp; Disputes.
 */
public class AdminComplaintAdapter
        extends BaseAdminAdapter<AdminComplaintRecord, ItemAdminComplaintBinding> {

    public AdminComplaintAdapter(
            @NonNull OnAdminItemClickListener<AdminComplaintRecord> itemClickListener
    ) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminComplaintBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminComplaintBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminComplaintBinding binding,
            @NonNull AdminComplaintRecord item
    ) {
        Context context = binding.getRoot().getContext();
        TicketPriority priority = item.getPriority();
        TicketStatus status = item.getStatus();

        binding.tvTicketCode.setText(item.getTicketCode());
        binding.tvTicketSubject.setText(item.getSubject());
        binding.tvTicketParties.setText(context.getString(
                R.string.admin_ticket_parties_format,
                item.getRaisedByName(),
                item.getAgainstName()
        ));

        binding.tvTicketPriorityBadge.setText(priority.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvTicketPriorityBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, priority.getBadgeColorRes()))
        );

        binding.tvTicketStatusBadge.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvTicketStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, status.getBadgeColorRes()))
        );

        boolean showDisputed = item.getTicketType() == TicketType.DISPUTE
                && item.getDisputedAmount() > 0.0;
        binding.tvTicketDisputedAmount.setVisibility(showDisputed ? View.VISIBLE : View.GONE);
        if (showDisputed) {
            binding.tvTicketDisputedAmount.setText(context.getString(
                    R.string.admin_ticket_disputed_amount_format,
                    CurrencyUtils.formatBdtExact(item.getDisputedAmount())
            ));
        }
    }
}
