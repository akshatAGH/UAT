/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

import com.auth0.jwt.exceptions.TokenExpiredException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Global exception handler for RESTful APIs.
 * This class handles various exceptions that may occur during the execution of the application.
 * It provides a consistent response format for error handling.
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RestExceptionHandler {

    private static String exceptionMessage(Exception ex) {
        String message = ex.getMessage();
        return message != null ? message : ex.getClass().getSimpleName();
    }

    /**
     * Handles custom application exceptions.
     * Handel {@link AppException} and provides a consistent error response.
     * Like :
     * <pre>
     * {@code
     * public void someServiceMethod() throws AppException {
     *     if (someCondition) {
     *          throw new AppException("An error occurred while processing the request.");
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the AppException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {AppException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerAppException(AppException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_INTERNAL_SERVER_ERROR).body(response);
    }
    
    /**
     * Handles undeclared throwable exceptions.
     * This method is used to handle exceptions that are not explicitly declared in the method signature.
     * It provides a consistent error response for such cases.
     *
     * @param ex the UndeclaredThrowableException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {UndeclaredThrowableException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerUndeclaredThrowableException(UndeclaredThrowableException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        log.error("UndeclaredThrowableException", ex);
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_INTERNAL_SERVER_ERROR).body(response);
    }

    /**
     * Handles user not allowed exceptions.
     * This method is used to handle exceptions that occur when a user is not authorized to perform a specific action.
     * It provides a consistent error response for such cases.
     * <pre>
     *     {@code
     *     public void someServiceMethod() throws UserNotAllowException {
     *          if (someCondition) {
     *               throw new UserNotAllowException("User is not allowed to perform this action.");
     *          }
     *     }
     *     }
     * </pre>
     *
     * @param ex the UserNotAllowException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(value = {UserNotAllowException.class})
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handlerUserNotAllowException(UserNotAllowException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setData(Map.of());
        return response;
    }

    /**
     * Handles invalid argument exceptions.
     * This method is used to handle exceptions that occur when an invalid argument is passed to a method.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod(String argument) throws InvalidArgumentException {
     *     if (argument == null) {
     *          throw new InvalidArgumentException("Invalid argument provided.");
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the InvalidArgumentException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {InvalidArgumentException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerInvalidArgumentException(InvalidArgumentException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST).body(response);
    }

    /**
     * Handles entity not found exceptions.
     * This method is used to handle exceptions that occur when an entity is not found in the database.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod(Long id) throws EntityNotFoundException {
     *     if (entity == null) {
     *          throw new EntityNotFoundException("Entity not found with ID: " + id);
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the EntityNotFoundException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {EntityNotFoundException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerEntityNotFoundException(EntityNotFoundException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_NOT_FOUND).body(response);
    }

    /**
     * Handles execution not allowed exceptions.
     * This method is used to handle exceptions that occur when an execution is not allowed.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod() throws ExecutionNotAllowException {
     *     if (someCondition) {
     *          throw new ExecutionNotAllowException("Execution not allowed.");
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the ExecutionNotAllowException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {ExecutionNotAllowException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerExecutionNotAllowException(ExecutionNotAllowException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_METHOD_NOT_ALLOWED).body(response);
    }

    /**
     * Handles require field validation exceptions.
     * This method is used to handle exceptions that occur when required fields are not validated.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod() throws RequireFieldValidationException {
     *     if (someCondition) {
     *          throw new RequireFieldValidationException("Required field validation failed.");
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the RequireFieldValidationException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {RequireFieldValidationException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerRequireFieldValidationException(RequireFieldValidationException ex) {
        log.error("RequireFieldValidationException occurred: ", ex);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST).body(response);
    }

    /**
     * Handles missing header exceptions.
     * This method is used to handle exceptions that occur when a required header is missing in the request.
     * It provides a consistent error response for such cases.
     *
     * @param ex the MissingHeaderException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(value = {MissingHeaderException.class})
    @ResponseBody
    public ResponseEntity<GlobalResponse<Object>> handlerMissingHeaderException(MissingHeaderException ex) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setMessage(ex.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setData(Map.of());
        return ResponseEntity.status(HttpServletResponse.SC_BAD_REQUEST).body(response);
    }

    /**
     * Handles method argument not valid exceptions.
     * This method is used to handle exceptions that occur when method arguments are not valid.
     * It provides a consistent error response for such cases.
     *
     * @param ex the MethodArgumentNotValidException to handle
     * @return a GlobalResponse containing the error response
     */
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

    /**
     * Handles IO exceptions.
     * This method is used to handle exceptions that occur during input/output operations.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod() throws IOException {
     *     if (someCondition) {
     *          throw new IOException("An error occurred during file operation.");
     *     }
     * }
     * }
     * </pre>
     *
     * @param ex the IOException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(IOException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleIOException(IOException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An error occurred during file operation.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }

    /**
     * Handles token expired exceptions.
     * This method is used to handle exceptions that occur when a JWT token has expired.
     * It provides a consistent error response for such cases.
     *
     * @param ex the TokenExpiredException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(TokenExpiredException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handleTokenExpiredException(TokenExpiredException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        globalResponse.setMessage("JWT Token has expired.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }

    /**
     * Handles authentication exceptions.
     * This method is used to handle exceptions that occur during authentication.
     * It provides a consistent error response for such cases.
     *
     * @param ex the AuthenticationException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public GlobalResponse<Object> handleAuthenticationException(AuthenticationException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        globalResponse.setMessage("Authentication failed.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }

    /**
     * Handles no handler found exceptions.
     * This method is used to handle exceptions that occur when a requested endpoint does not exist.
     * It provides a consistent error response for such cases.
     *
     * @param ex the NoHandlerFoundException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public GlobalResponse<Object> handleNoHandlerFoundException(NoHandlerFoundException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_NOT_FOUND);
        globalResponse.setMessage("The endpoint you requested does not exist.");
        globalResponse.setData(Map.of("information", ex.getMessage()));
        return globalResponse;
    }

    /**
     * Handles HTTP request method not supported exceptions.
     * This method is used to handle exceptions that occur when a request method is not supported for a specific endpoint.
     * It provides a consistent error response for such cases.
     *
     * @param ex the HttpRequestMethodNotSupportedException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public GlobalResponse<Object> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        globalResponse.setMessage("Request method not supported for this endpoint.");
        globalResponse.setData(Map.of("method", ex.getMethod()));
        return globalResponse;
    }

    /**
     * Handles null pointer exceptions.
     * This method is used to handle exceptions that occur when a null value is encountered unexpectedly.
     * It provides a consistent error response for such cases.
     *
     * @param ex the NullPointerException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<GlobalResponse<Object>> handleNullPointerException(NullPointerException ex, HttpServletRequest request) {
        // Console logs previously omitted stacktraces; log the failing request context to make NPEs actionable.
        log.error("NullPointerException occurred for {} {}?{}",
                request.getMethod(),
                request.getRequestURI(),
                request.getQueryString(),
                ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        globalResponse.setMessage("A server error occurred due to some null value. Please contact support.");
        globalResponse.setData(Collections.emptyMap());
        return new ResponseEntity<>(globalResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Handles missing request header exceptions.
     * This method is used to handle exceptions that occur when a required request header is missing.
     * It provides a consistent error response for such cases.
     *
     * @param ex the MissingRequestHeaderException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<GlobalResponse<Object>> handleMissingHeaderException(MissingRequestHeaderException ex) {
        GlobalResponse<Object> errorResponse = new GlobalResponse<>();
        errorResponse.setStatus(HttpStatus.BAD_REQUEST.value());
        errorResponse.setData(Map.of());
        errorResponse.setMessage("Required header " + ex.getHeaderName() + " is not present.");
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles missing servlet request parameter exceptions.
     * This method is used to handle exceptions that occur when a required request parameter is missing.
     * It provides a consistent error response for such cases.
     *
     * @param ex the MissingServletRequestParameterException to handle
     * @return a ResponseEntity containing the error response
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<GlobalResponse<Object>> handleMissingParameterException(MissingServletRequestParameterException ex) {
        GlobalResponse<Object> errorResponse = new GlobalResponse<>();
        errorResponse.setStatus(HttpStatus.BAD_REQUEST.value());
        errorResponse.setData(Map.of());
        errorResponse.setMessage("Required request parameter " + ex.getParameterName() + " is not present.");
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public GlobalResponse<Object> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        globalResponse.setMessage("Invalid value for request parameter '" + ex.getName() + "'.");
        globalResponse.setData(Map.of(
                "parameter", ex.getName(),
                "value", ex.getValue() == null ? "" : String.valueOf(ex.getValue()),
                "expectedType", ex.getRequiredType() == null ? "" : ex.getRequiredType().getSimpleName()
        ));
        return globalResponse;
    }

    /**
     * Handles JSON processing exceptions.
     * This method is used to handle exceptions that occur during JSON processing.
     * It provides a consistent error response for such cases.
     *
     * @param ex the JsonProcessingException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(JsonProcessingException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleJsonProcessingException(JsonProcessingException ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }

    /**
     * Handles generic exceptions.
     * This method is used to handle any other exceptions that are not explicitly handled by other methods.
     * It provides a consistent error response for such cases.
     * <pre>
     * {@code
     * public void someServiceMethod() throws Exception {
     *     if (someCondition) {
     *          throw new Exception("An unexpected error occurred.");
     *      }
     * }
     * }
     * </pre>
     *
     * @param ex the Exception to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleGenericException(Exception ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }

    /**
     * Handles servlet exceptions.
     * This method is used to handle exceptions that occur during servlet processing.
     * It provides a consistent error response for such cases.
     *
     * @param ex the ServletException to handle
     * @return a GlobalResponse containing the error response
     */
    @ExceptionHandler(ServletException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public GlobalResponse<Object> handleServletException(ServletException ex) {
        log.error("An unexpected error occurred: ", ex);
        GlobalResponse<Object> globalResponse = new GlobalResponse<>();
        globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        globalResponse.setMessage("An unexpected error occurred.");
        globalResponse.setData(Map.of("details", exceptionMessage(ex)));
        return globalResponse;
    }
}
