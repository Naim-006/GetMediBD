package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a customer complaint or financial dispute ticket.
 */
public final class AdminComplaintRecord extends BaseAdminRecord {

    @NonNull
    private final String ticketCode;
    @NonNull
    private final TicketType ticketType;
    @NonNull
    private final String subject;
    @NonNull
    private final String description;
    @NonNull
    private final String raisedByName;
    @NonNull
    private final String againstName;
    @Nullable
    private final String linkedOrderCode;
    private final double disputedAmount;
    @NonNull
    private final TicketPriority priority;
    @NonNull
    private final TicketStatus status;
    @Nullable
    private final String resolutionNote;

    public AdminComplaintRecord(
            @NonNull String id,
            @NonNull String ticketCode,
            @NonNull TicketType ticketType,
            @NonNull String subject,
            @NonNull String description,
            @NonNull String raisedByName,
            @NonNull String againstName,
            @Nullable String linkedOrderCode,
            double disputedAmount,
            @NonNull TicketPriority priority,
            @NonNull TicketStatus status,
            @Nullable String resolutionNote,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.ticketCode = ticketCode;
        this.ticketType = ticketType;
        this.subject = subject;
        this.description = description;
        this.raisedByName = raisedByName;
        this.againstName = againstName;
        this.linkedOrderCode = linkedOrderCode;
        this.disputedAmount = disputedAmount;
        this.priority = priority;
        this.status = status;
        this.resolutionNote = resolutionNote;
    }

    @NonNull
    public String getTicketCode() {
        return ticketCode;
    }

    @NonNull
    public TicketType getTicketType() {
        return ticketType;
    }

    @NonNull
    public String getSubject() {
        return subject;
    }

    @NonNull
    public String getDescription() {
        return description;
    }

    @NonNull
    public String getRaisedByName() {
        return raisedByName;
    }

    @NonNull
    public String getAgainstName() {
        return againstName;
    }

    @Nullable
    public String getLinkedOrderCode() {
        return linkedOrderCode;
    }

    public double getDisputedAmount() {
        return disputedAmount;
    }

    @NonNull
    public TicketPriority getPriority() {
        return priority;
    }

    @NonNull
    public TicketStatus getStatus() {
        return status;
    }

    @Nullable
    public String getResolutionNote() {
        return resolutionNote;
    }

    @NonNull
    public AdminComplaintRecord withTransition(
            @NonNull TicketStatus newStatus,
            @Nullable String note
    ) {
        return new AdminComplaintRecord(
                getId(),
                ticketCode,
                ticketType,
                subject,
                description,
                raisedByName,
                againstName,
                linkedOrderCode,
                disputedAmount,
                priority,
                newStatus,
                note,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return ticketCode + " " + subject + " " + raisedByName + " " + againstName + " "
                + (linkedOrderCode != null ? linkedOrderCode : "");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminComplaintRecord)) return false;
        AdminComplaintRecord that = (AdminComplaintRecord) o;
        return Double.compare(that.disputedAmount, disputedAmount) == 0
                && getId().equals(that.getId())
                && ticketCode.equals(that.ticketCode)
                && ticketType == that.ticketType
                && priority == that.priority
                && status == that.status
                && Objects.equals(resolutionNote, that.resolutionNote);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), ticketCode, ticketType, priority, status);
    }
}
