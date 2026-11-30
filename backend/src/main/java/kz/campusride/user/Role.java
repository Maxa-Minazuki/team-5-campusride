package kz.campusride.user;

/**
 * Application roles. A driver can also book other trips as a passenger,
 * a passenger cannot publish trips.
 */
public enum Role {
    PASSENGER,
    DRIVER,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
