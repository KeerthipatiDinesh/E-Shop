package com.orderservice.exception;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.orderservice.dto.Response;
import com.orderservice.dto.ResponseStatus;



@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Response<Object>> handleIllegalArgument(IllegalArgumentException ex) {
        Response<Object> response = new Response<>(ResponseStatus.BAD_REQUEST, ex.getMessage());
        return ResponseEntity.status(ResponseStatus.BAD_REQUEST.getCode()).body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Response<Object>> handleRuntime(RuntimeException ex) {
        Response<Object> response = new Response<>(ResponseStatus.SERVER_ERROR, ex.getMessage());
        return ResponseEntity.status(ResponseStatus.SERVER_ERROR.getCode()).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Object>> handleGeneral(Exception ex) {
        Response<Object> response = new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + ex.getMessage());
        return ResponseEntity.status(ResponseStatus.SERVER_ERROR.getCode()).body(response);
    }
}

