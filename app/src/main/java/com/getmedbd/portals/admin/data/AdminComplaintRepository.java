package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.TicketStatus;

import java.util.List;

/**
 * Repository contract for Admin Complaint &amp; Dispute Management.
 */
public interface AdminComplaintRepository {

    void getAllTickets(@NonNull AdminDataCallback<List<AdminComplaintRecord>> callback);

    void transitionTicket(
            @NonNull String ticketId,
            @NonNull TicketStatus targetStatus,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminComplaintRecord> callback
    );
}
