/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.exception;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;


@RestControllerAdvice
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
}
