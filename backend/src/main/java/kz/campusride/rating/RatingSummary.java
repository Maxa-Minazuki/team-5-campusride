package kz.campusride.rating;

/**
 * Aggregated rating of a user.
 *
 * @param average average score, 0 when there are no ratings
 * @param count   number of ratings received
 */
public record RatingSummary(Double average, Long count) {

    private static final double ROUNDING = 10.0;

    public static RatingSummary empty() {
        return new RatingSummary(0.0, 0L);
    }

    public double roundedAverage() {
        return average == null ? 0 : Math.round(average * ROUNDING) / ROUNDING;
    }

    public long safeCount() {
        return count == null ? 0 : count;
    }
}
