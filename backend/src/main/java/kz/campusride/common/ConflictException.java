package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Request conflicts with the current state of the resource (HTTP CONFLICT).
 */
public class ConflictException extends ApiException {

    public ConflictException(String code, String message) {
        super(code, message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
