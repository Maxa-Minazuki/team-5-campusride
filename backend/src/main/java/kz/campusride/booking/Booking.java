package kz.campusride.booking;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import kz.campusride.common.ConflictException;
import kz.campusride.trip.Trip;
import kz.campusride.user.User;

/**
 * Seat reservation of a passenger in a trip. It is the association entity of the
 * many-to-many relation between users and trips.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private User passenger;

    @Column(nullable = false)
    private short seats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {
        // required by JPA
    }

    public Booking(Trip trip, User passenger, int seats, Instant createdAt) {
        this.trip = trip;
        this.passenger = passenger;
        this.seats = (short) seats;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void confirm() {
        requireStatus(BookingStatus.PENDING, "confirm");
        status = BookingStatus.CONFIRMED;
    }

    public void reject() {
        requireStatus(BookingStatus.PENDING, "reject");
        status = BookingStatus.REJECTED;
    }

    public void cancel() {
        if (!status.isActive()) {
            throw illegal("cancel");
        }
        status = BookingStatus.CANCELLED;
    }

    public boolean belongsTo(User user) {
        return passenger.sameAs(user);
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    private void requireStatus(BookingStatus expected, String action) {
        if (status != expected) {
            throw illegal(action);
        }
    }

    private ConflictException illegal(String action) {
        return new ConflictException("BOOKING_ILLEGAL_TRANSITION",
                "Cannot " + action + " a booking in status " + status);
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public User getPassenger() {
        return passenger;
    }

    public int getSeats() {
        return seats;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
