package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends AppStoreException {
    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
    }
}
