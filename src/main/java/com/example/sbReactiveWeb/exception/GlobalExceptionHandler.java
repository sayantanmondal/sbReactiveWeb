package com.example.sbReactiveWeb.exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;

@ControllerAdvice
public class GlobalExceptionHandler {

    public ResponseEntity<String> handleRateLimiter(){
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body("too many requests");


    }

}
