package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.TicketStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AdminComplaintRepository} backed by an empty in-memory collection.
 * Starts empty (no fake records) while enforcing {@link TicketStatus#canTransitionTo(TicketStatus)}
 * until Supabase Retrofit endpoints are wired.
 */
public class LocalAdminComplaintRepository implements AdminComplaintRepository {

    private final Map<String, AdminComplaintRecord> store = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/complaints_disputes?select=*
     */
    @Override
    public void getAllTickets(@NonNull AdminDataCallback<List<AdminComplaintRecord>> callback) {
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/complaints_disputes?id=eq.<ticketId>
     */
    @Override
    public void transitionTicket(
            @NonNull String ticketId,
            @NonNull TicketStatus targetStatus,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminComplaintRecord> callback
    ) {
        AdminComplaintRecord existing = store.get(ticketId);
        if (existing == null) {
            callback.onError("Ticket record not found: " + ticketId);
            return;
        }
        if (!existing.getStatus().canTransitionTo(targetStatus)) {
            callback.onError("Invalid state transition from " + existing.getStatus().name());
            return;
        }
        AdminComplaintRecord updated = existing.withTransition(targetStatus, note.trim());
        store.put(ticketId, updated);
        callback.onSuccess(updated);
    }
}
