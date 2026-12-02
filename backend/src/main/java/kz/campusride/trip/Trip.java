package kz.campusride.trip;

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
import java.util.function.Supplier;
import kz.campusride.geo.GeoPoint;
import kz.campusride.user.User;
import kz.campusride.vehicle.Vehicle;

/**
 * Ride published by a driver. Status and seat counters can change only through the
 * {@link TripState} objects, so there are intentionally no public setters for them.
 */
@Entity
@Table(name = "trips")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private User driver;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "origin_address", nullable = false)
    private String originAddress;

    @Column(name = "origin_lat", nullable = false)
    private double originLat;

    @Column(name = "origin_lng", nullable = false)
    private double originLng;

    @Column(name = "destination_address", nullable = false)
    private String destinationAddress;

    @Column(name = "destination_lat", nullable = false)
    private double destinationLat;

    @Column(name = "destination_lng", nullable = false)
    private double destinationLng;

    @Column(name = "departure_time", nullable = false)
    private Instant departureTime;

    @Column(name = "total_seats", nullable = false)
    private short totalSeats;

    @Column(name = "available_seats", nullable = false)
    private short availableSeats;

    @Column(name = "price_per_seat", nullable = false)
    private int pricePerSeat;

    @Column(length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripStatus status = TripStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "share_token", unique = true, length = 32)
    private String shareToken;

    protected Trip() {
        // required by JPA
    }

    public static TripBuilder builder() {
        return new TripBuilder();
    }

    // ---- behaviour delegated to the current state ----

    public boolean acceptsBookings() {
        return state().acceptsBookings();
    }

    public boolean isChatOpen() {
        return state().chatOpen();
    }

    public boolean areBookingsEditable() {
        return state().bookingsEditable();
    }

    public void reserveSeats(int seats) {
        state().reserveSeats(this, seats);
    }

    public void releaseSeats(int seats) {
        state().releaseSeats(this, seats);
    }

    public void start() {
        state().start(this);
    }

    public void complete() {
        state().complete(this);
    }

    public void cancel() {
        state().cancel(this);
    }

    /**
     * Returns the public share token, creating it on first use. A token never changes,
     * so a link sent to a friend keeps working.
     *
     * @param generator source of new tokens
     * @return share token
     */
    public String shareToken(Supplier<String> generator) {
        if (shareToken == null) {
            shareToken = generator.get();
        }
        return shareToken;
    }

    public boolean isDrivenBy(User user) {
        return driver.sameAs(user);
    }

    public boolean hasDeparted(Instant now) {
        return !departureTime.isAfter(now);
    }

    public GeoPoint origin() {
        return new GeoPoint(originLat, originLng);
    }

    public GeoPoint destination() {
        return new GeoPoint(destinationLat, destinationLng);
    }

    // ---- mutators reserved for TripState implementations (package-private) ----

    void changeStatus(TripStatus newStatus) {
        this.status = newStatus;
    }

    void changeAvailableSeats(int delta) {
        int updated = availableSeats + delta;
        if (updated < 0 || updated > totalSeats) {
            throw new IllegalStateException("Seat counter out of range: " + updated + "/" + totalSeats);
        }
        this.availableSeats = (short) updated;
    }

    TripState state() {
        return TripStates.of(status);
    }

    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    // ---- initialisation used only by TripBuilder ----

    void init(TripBuilder b) {
        this.driver = b.driver;
        this.vehicle = b.vehicle;
        this.originAddress = b.originAddress;
        this.originLat = b.origin.lat();
        this.originLng = b.origin.lng();
        this.destinationAddress = b.destinationAddress;
        this.destinationLat = b.destination.lat();
        this.destinationLng = b.destination.lng();
        this.departureTime = b.departureTime;
        this.totalSeats = (short) b.seats;
        this.availableSeats = (short) b.seats;
        this.pricePerSeat = b.pricePerSeat;
        this.notes = b.notes;
        this.createdAt = b.createdAt;
        this.updatedAt = b.createdAt;
    }

    // ---- getters ----

    public Long getId() {
        return id;
    }

    public User getDriver() {
        return driver;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public String getOriginAddress() {
        return originAddress;
    }

    public String getDestinationAddress() {
        return destinationAddress;
    }

    public Instant getDepartureTime() {
        return departureTime;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public int getPricePerSeat() {
        return pricePerSeat;
    }

    public String getNotes() {
        return notes;
    }

    public TripStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
