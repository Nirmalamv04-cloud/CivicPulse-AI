package com.civicpulse.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidFileException extends ApiException {

    public InvalidFileException(String message) {
        super(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_FILE, message);
    }
}
