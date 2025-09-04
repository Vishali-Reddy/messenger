package com.webSocketSTOMP.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(FeignClientException.class)
    public ResponseEntity<ErrorResponse> handleFeignClientException(FeignClientException e){

        ErrorDto error=new ErrorDto(404,e.getErrorMessage());
        ErrorResponse errorResponse = new ErrorResponse(
                false,
                e.getMessage(),
                new ArrayList(),
                error
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
 }
}
