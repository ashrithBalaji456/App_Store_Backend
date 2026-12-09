package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidStateException extends AppStoreException {
    public InvalidStateException(String message) {
        super(HttpStatus.CONFLICT, "INVALID_STATE", message);
    }
}
