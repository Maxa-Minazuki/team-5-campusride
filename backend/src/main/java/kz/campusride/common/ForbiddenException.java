package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Caller is authenticated but not allowed to do this (HTTP FORBIDDEN).
 */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String code, String message) {
        super(code, message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.FORBIDDEN;
    }
}
