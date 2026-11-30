package kz.campusride.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import kz.campusride.user.Role;

/**
 * Request and response bodies of the auth and user endpoints.
 */
public final class UserDtos {

    private static final String PHONE_REGEX = "^\\+?[0-9]{10,15}$";
    private static final String PASSWORD_REGEX = "^(?=.*\\p{L})(?=.*\\d).+$";

    private UserDtos() {
    }

    /**
     * Registration form.
     *
     * @param email     university e-mail
     * @param password  8-72 characters with at least one letter and one digit
     * @param fullName  display name
     * @param role      PASSENGER or DRIVER
     * @param facultyId optional faculty
     * @param phone     optional phone number
     */
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72)
            @Pattern(regexp = PASSWORD_REGEX, message = "must contain a letter and a digit") String password,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotNull Role role,
            Long facultyId,
            @Pattern(regexp = PHONE_REGEX, message = "must be 10-15 digits") String phone) {

        @Override
        public String toString() {
            return "RegisterRequest[email=" + email + ", role=" + role + "]";
        }
    }

    /**
     * Login form.
     *
     * @param email    e-mail
     * @param password password
     */
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {

        @Override
        public String toString() {
            return "LoginRequest[email=" + email + "]";
        }
    }

    /**
     * Profile update form.
     *
     * @param fullName  display name
     * @param phone     optional phone number
     * @param facultyId optional faculty
     */
    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @Pattern(regexp = PHONE_REGEX, message = "must be 10-15 digits") String phone,
            Long facultyId) {
    }

    /**
     * Faculty view.
     *
     * @param id     id
     * @param code   short code
     * @param nameKk name in Kazakh
     * @param nameRu name in Russian
     */
    public record FacultyResponse(Long id, String code, String nameKk, String nameRu) {
    }

    /**
     * Full profile, returned only to the owner.
     *
     * @param id          id
     * @param email       e-mail
     * @param fullName    name
     * @param phone       phone
     * @param role        role
     * @param faculty     faculty
     * @param rating      average rating
     * @param ratingCount ratings received
     * @param createdAt   registration time
     */
    public record UserResponse(Long id, String email, String fullName, String phone, Role role,
                               FacultyResponse faculty, double rating, long ratingCount, Instant createdAt) {
    }

    /**
     * Public profile visible to other users; contains no contact data.
     *
     * @param id          id
     * @param fullName    name
     * @param role        role
     * @param faculty     faculty
     * @param rating      average rating
     * @param ratingCount ratings received
     */
    public record PublicUserResponse(Long id, String fullName, Role role, FacultyResponse faculty,
                                     double rating, long ratingCount) {
    }

    /**
     * Successful authentication.
     *
     * @param token     JWT access token
     * @param tokenType always "Bearer"
     * @param expiresIn lifetime in seconds
     * @param user      current user profile
     */
    public record AuthResponse(String token, String tokenType, long expiresIn, UserResponse user) {
    }
}
