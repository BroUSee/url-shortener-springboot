package com.timepass.url_shortner.exceptionhandler;


import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.timepass.url_shortner.exception.AliasAlreadyOccupied;
import com.timepass.url_shortner.exception.UrlExpireException;
import com.timepass.url_shortner.exception.UrlNotFound;
import com.timepass.url_shortner.exception.WrongUrlException;

import org.springframework.dao.DuplicateKeyException;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(RuntimeException.class)
        public ResponseEntity<ErrorResponse> runtimeException(Throwable throwable) {
                ErrorResponse errorResponse = new ErrorResponse(LocalDateTime.now(),
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Internal Server Error",
                                "INTERNAL SERVER ERROR");

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(errorResponse);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> methodArgumentException(MethodArgumentNotValidException ex){
                return build(ex, HttpStatus.BAD_REQUEST, "Validation Exception");
        }

        @ExceptionHandler(UrlNotFound.class)
        public ResponseEntity<ErrorResponse> urlNotFound(UrlNotFound urlNotFound) {
                return build(urlNotFound, HttpStatus.NOT_FOUND, "NOT FOUND");
        }

        @ExceptionHandler(WrongUrlException.class)
        public ResponseEntity<ErrorResponse> wrongUrlExcpetion(Exception exception) {
                return build(exception, HttpStatus.BAD_REQUEST, "WRONG URL");
        }

        @ExceptionHandler(DuplicateKeyException.class)
        public ResponseEntity<ErrorResponse> duplicateKeyException(DuplicateKeyException exception) {
                return aliasAlreadyExists(exception);
        }

        @ExceptionHandler(AliasAlreadyOccupied.class)
        public ResponseEntity<ErrorResponse> aliasAlreadyExists(Exception exception) {
                return build(exception, HttpStatus.CONFLICT, "Alias Already Exists");

        }

        @ExceptionHandler(UrlExpireException.class)
        public ResponseEntity<ErrorResponse> urlExpire(UrlExpireException ex) {
                return build(ex, HttpStatus.GONE, "Url Expire Exception");
        }

        private ResponseEntity<ErrorResponse> build(Exception ex, HttpStatus status, String msg) {
                String errMsg = ex.getMessage();
                if(ex instanceof MethodArgumentNotValidException e){
                        errMsg = e.getFieldError().getDefaultMessage();
                }
                ErrorResponse errorResponse = new ErrorResponse(LocalDateTime.now(),
                                status,
                                msg,
                                errMsg);

                return ResponseEntity.status(status)
                                .body(errorResponse);
        }
}
