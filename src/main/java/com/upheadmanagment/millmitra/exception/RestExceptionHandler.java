/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

import com.auth0.jwt.exceptions.TokenExpiredException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RestExceptionHandler {

    @ExceptionHandler(value = {AppException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerAppException(AppException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_INTERNAL_SERVER_ERROR)
                .body(response);
    }

    @ExceptionHandler(value = {UndeclaredThrowableException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerUndeclaredThrowableException(UndeclaredThrowableException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        log.error("UndeclaredThrowableException", ex);
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_INTERNAL_SERVER_ERROR)
                .body(response);
    }

    @ExceptionHandler(value = {UserNotAllowException.class})
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handlerUserNotAllowException(UserNotAllowException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setData(Map.of());
        return response;
    }

    @ExceptionHandler(value = {InvalidArgumentException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerInvalidArgumentException(InvalidArgumentException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(value = {EntityNotFoundException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerEntityNotFoundException(EntityNotFoundException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_NOT_FOUND)
                .body(response);
    }

    @ExceptionHandler(value = {ExecutionNotAllowException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerExecutionNotAllowException(ExecutionNotAllowException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_METHOD_NOT_ALLOWED)
                .body(response);
    }

    @ExceptionHandler(value = {RequireFieldValidationException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerRequireFieldValidationException(RequireFieldValidationException ex) {
        log.error("RequireFieldValidationException occurred: ", ex);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(value = {MissingHeaderException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerMissingHeaderException(MissingHeaderException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public GlobalResponse<Object> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        globalResponse.setMessage("Validation failed for one or more fields.");
        globalResponse.setData(Map.of("validationErrors", errors));
        return globalResponse;
    }

    @ExceptionHandler(IOException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleIOException(IOException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An error occurred during file operation.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(TokenExpiredException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handleTokenExpiredException(TokenExpiredException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        globalResponse.setMessage("JWT Token has expired.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handleAuthenticationException(AuthenticationException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        globalResponse.setMessage("Authentication failed.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public GlobalResponse<Object> handleNoHandlerFoundException(NoHandlerFoundException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_NOT_FOUND);
        globalResponse.setMessage("The endpoint you requested does not exist.");
        globalResponse.setData(Map.of("information", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public GlobalResponse<Object> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        globalResponse.setMessage("Request method not supported for this endpoint.");
        globalResponse.setData(Map.of("method", ex.getMethod()));
        return globalResponse;
    }

    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<GlobalResponse<Object>> handleNullPointerException(NullPointerException ex) {
        log.error("NullPointerException occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        globalResponse.setMessage("A server error occurred due to some null value. Please contact support.");
        globalResponse.setData(Collections.emptyMap());
        return new ResponseEntity<>(globalResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<GlobalResponse<Object>> handleMissingHeaderException(
            MissingRequestHeaderException ex) {
        GlobalResponse<Object> errorResponse = new GlobalResponse<>();
        errorResponse.setStatus(HttpStatus.BAD_REQUEST.value());
        errorResponse.setData(Map.of());
        errorResponse.setMessage("Required header " + ex.getHeaderName() + " is not present.");
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<GlobalResponse<Object>> handleMissingParameterException(
            MissingServletRequestParameterException ex) {
        GlobalResponse<Object> errorResponse = new GlobalResponse<>();
        errorResponse.setStatus(HttpStatus.BAD_REQUEST.value());
        errorResponse.setData(Map.of());
        errorResponse.setMessage("Required request parameter " + ex.getParameterName() + " is not present.");
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(JsonProcessingException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleJsonProcessingException(JsonProcessingException ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleGenericException(Exception ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }

    @ExceptionHandler(ServletException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleServletException(ServletException ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", ex.getMessage()));
        return globalResponse;
    }
}
