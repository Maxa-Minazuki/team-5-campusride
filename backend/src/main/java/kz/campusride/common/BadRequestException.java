package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Request breaks a business rule (HTTP BAD REQUEST).
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String code, String message) {
        super(code, message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
