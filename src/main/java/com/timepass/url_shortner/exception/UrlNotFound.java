package com.timepass.url_shortner.exception;


public class UrlNotFound extends IllegalArgumentException{
    public UrlNotFound(String msg){
        super(msg);
    }
}
