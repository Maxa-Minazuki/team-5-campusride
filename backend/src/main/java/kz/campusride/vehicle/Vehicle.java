package kz.campusride.vehicle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import kz.campusride.user.User;

/**
 * Car registered by a driver. A driver can own several vehicles (1:N).
 * Vehicles used by past trips are never deleted, only deactivated.
 */
@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 50)
    private String make;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(name = "plate_number", nullable = false, unique = true, length = 15)
    private String plateNumber;

    @Column(nullable = false)
    private short seats;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Vehicle() {
        // required by JPA
    }

    public Vehicle(User owner, String make, String model, String color, String plateNumber, int seats) {
        this.owner = owner;
        this.make = make;
        this.model = model;
        this.color = color;
        this.plateNumber = plateNumber;
        this.seats = (short) seats;
    }

    public boolean isOwnedBy(User user) {
        return owner.sameAs(user);
    }

    public void deactivate() {
        this.active = false;
    }

    public String displayName() {
        return make + " " + model + " (" + color + ")";
    }

    public Long getId() {
        return id;
    }

    public User getOwner() {
        return owner;
    }

    public String getMake() {
        return make;
    }

    public String getModel() {
        return model;
    }

    public String getColor() {
        return color;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public int getSeats() {
        return seats;
    }

    public boolean isActive() {
        return active;
    }
}
