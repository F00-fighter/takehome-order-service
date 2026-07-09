package io.farrel_dharmawan.take_home_test.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ItemsImmutableException extends RuntimeException {
    public ItemsImmutableException(String message) {
        super(message);
    }
}