package kz.campusride.complaint;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import kz.campusride.user.User;

/**
 * Request and response bodies of the complaint endpoints.
 */
public final class ComplaintDtos {

    private ComplaintDtos() {
    }

    /**
     * New complaint.
     *
     * @param reportedId participant being reported
     * @param reason     reason
     * @param comment    optional details
     */
    public record CreateComplaintRequest(@NotNull Long reportedId, @NotNull ComplaintReason reason,
                                         @Size(max = 500) String comment) {
    }

    /**
     * Person shown in a complaint.
     *
     * @param id         user id
     * @param fullName   name
     * @param enabled    whether the account is active
     * @param complaints complaints received in total (filled for the reported person)
     */
    public record Person(Long id, String fullName, boolean enabled, Long complaints) {

        static Person of(User user, Long complaints) {
            return new Person(user.getId(), user.getFullName(), user.isEnabled(), complaints);
        }
    }

    /**
     * Complaint view.
     *
     * @param id         id
     * @param tripId     trip
     * @param reporter   who complained
     * @param reported   who is reported
     * @param reason     reason
     * @param comment    details
     * @param status     review state
     * @param createdAt  time
     * @param resolvedAt review time
     */
    public record ComplaintResponse(Long id, Long tripId, Person reporter, Person reported, ComplaintReason reason,
                                    String comment, ComplaintStatus status, Instant createdAt, Instant resolvedAt) {
    }
}
