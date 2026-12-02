package kz.campusride.complaint;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import kz.campusride.common.ConflictException;
import kz.campusride.trip.Trip;
import kz.campusride.user.User;

/**
 * Complaint of one trip participant about another. Reviewed by an administrator, who can
 * block the reported account.
 */
@Entity
@Table(name = "complaints")
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_id", nullable = false)
    private User reported;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintReason reason;

    @Column(length = 500)
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected Complaint() {
        // required by JPA
    }

    public Complaint(Trip trip, User reporter, User reported, ComplaintReason reason, String comment,
                     Instant createdAt) {
        this.trip = trip;
        this.reporter = reporter;
        this.reported = reported;
        this.reason = reason;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public void resolve(Instant at) {
        if (status == ComplaintStatus.RESOLVED) {
            throw new ConflictException("COMPLAINT_ALREADY_RESOLVED", "Complaint is already resolved");
        }
        status = ComplaintStatus.RESOLVED;
        resolvedAt = at;
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public User getReporter() {
        return reporter;
    }

    public User getReported() {
        return reported;
    }

    public ComplaintReason getReason() {
        return reason;
    }

    public String getComment() {
        return comment;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
