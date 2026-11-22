package com.timepass.url_shortner.exception;


public class WrongUrlException extends RuntimeException {
    public WrongUrlException(String msg) {
        super(msg);
    }
}
