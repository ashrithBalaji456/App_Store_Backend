package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends AppStoreException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }
}
