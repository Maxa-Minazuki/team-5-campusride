package kz.campusride.user;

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
import java.util.Objects;

/**
 * Registered member of the university community.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id")
    private Faculty faculty;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "telegram_chat_id", unique = true)
    private Long telegramChatId;

    @Column(name = "telegram_link_code", unique = true, length = 32)
    private String telegramLinkCode;

    protected User() {
        // required by JPA
    }

    public User(String email, String passwordHash, String fullName, Role role, Faculty faculty) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.faculty = faculty;
    }

    public boolean isDriver() {
        return role == Role.DRIVER;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean sameAs(User other) {
        return other != null && Objects.equals(id, other.id);
    }

    public void updateProfile(String newFullName, String newPhone, Faculty newFaculty) {
        this.fullName = newFullName;
        this.phone = newPhone;
        this.faculty = newFaculty;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** Starts linking: the code is sent to the bot as /start &lt;code&gt;. */
    public void startTelegramLink(String code) {
        this.telegramLinkCode = code;
    }

    /** Finishes linking: the chat id is known, the one-time code is consumed. */
    public void linkTelegram(Long chatId) {
        this.telegramChatId = chatId;
        this.telegramLinkCode = null;
    }

    public void unlinkTelegram() {
        this.telegramChatId = null;
        this.telegramLinkCode = null;
    }

    public Long getTelegramChatId() {
        return telegramChatId;
    }

    public boolean isTelegramLinked() {
        return telegramChatId != null;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public Faculty getFaculty() {
        return faculty;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
