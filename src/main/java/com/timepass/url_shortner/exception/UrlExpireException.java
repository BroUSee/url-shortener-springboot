package com.timepass.url_shortner.exception;

public class UrlExpireException extends UrlNotFound{
    public UrlExpireException(String msg) {
        super(msg);
    }
}
