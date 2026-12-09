package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class ExternalIntegrationException extends AppStoreException {
    public ExternalIntegrationException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    public ExternalIntegrationException(HttpStatus status, String code, String message, Throwable cause) {
        super(status, code, message, cause);
    }
}
