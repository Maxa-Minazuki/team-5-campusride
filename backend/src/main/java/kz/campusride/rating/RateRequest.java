package kz.campusride.rating;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Rating form.
 *
 * @param rateeId user being rated
 * @param score   1-5
 * @param comment optional comment
 */
public record RateRequest(@NotNull Long rateeId, @NotNull @Min(1) @Max(5) Integer score,
                          @Size(max = 500) String comment) {
}
