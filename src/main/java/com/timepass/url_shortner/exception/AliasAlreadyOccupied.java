package com.timepass.url_shortner.exception;


public class AliasAlreadyOccupied extends WrongUrlException {
    public AliasAlreadyOccupied(String msg) {
        super(msg);
    }
}
