package kz.campusride.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Single error format returned by every endpoint of the API.
 *
 * @param timestamp  moment the error happened
 * @param status     HTTP status code
 * @param error      HTTP reason phrase
 * @param code       stable machine-readable code the frontend translates
 * @param message    human-readable description in English
 * @param path       request path
 * @param violations field-level validation problems, if any
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        List<FieldViolation> violations) {

    /**
     * One invalid request field.
     *
     * @param field   field name
     * @param message why the value is rejected
     */
    public record FieldViolation(String field, String message) {
    }
}
