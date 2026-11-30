package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Caller is not authenticated or credentials are wrong (HTTP UNAUTHORIZED).
 */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String code, String message) {
        super(code, message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
