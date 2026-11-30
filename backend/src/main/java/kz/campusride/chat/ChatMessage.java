package kz.campusride.chat;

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
import kz.campusride.trip.Trip;
import kz.campusride.user.User;

/**
 * Message in a trip chat. System messages have no sender and store a translatable
 * code like {@code PASSENGER_JOINED|Aigerim}.
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id")
    private User sender;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(nullable = false)
    private boolean system;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ChatMessage() {
        // required by JPA
    }

    private ChatMessage(Trip trip, User sender, String content, boolean system, Instant createdAt) {
        this.trip = trip;
        this.sender = sender;
        this.content = content;
        this.system = system;
        this.createdAt = createdAt;
    }

    public static ChatMessage fromUser(Trip trip, User sender, String content, Instant createdAt) {
        return new ChatMessage(trip, sender, content, false, createdAt);
    }

    public static ChatMessage systemNotice(Trip trip, String content, Instant createdAt) {
        return new ChatMessage(trip, null, content, true, createdAt);
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public User getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public boolean isSystem() {
        return system;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
