package kz.campusride.common;

import org.springframework.http.HttpStatus;

/**
 * Requested resource does not exist (HTTP NOT FOUND).
 */
public class NotFoundException extends ApiException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
