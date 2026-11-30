package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Base class for expected business errors. Carries the HTTP status and a stable
 * error code so that the frontend can show a translated message.
 */
public abstract class ApiException extends RuntimeException {

    private final String code;

    protected ApiException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public abstract HttpStatus getStatus();
}
