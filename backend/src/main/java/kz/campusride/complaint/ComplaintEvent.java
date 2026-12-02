package kz.campusride.complaint;

/**
 * Published when a complaint is filed (Observer pattern): administrators get notified
 * without the complaint module knowing how.
 *
 * @param complaintId  complaint id
 * @param tripId       trip id
 * @param reportedName name of the reported participant
 */
public record ComplaintEvent(Long complaintId, Long tripId, String reportedName) {
}
