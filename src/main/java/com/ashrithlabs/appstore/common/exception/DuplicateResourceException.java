package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends AppStoreException {
    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", message);
    }
}
