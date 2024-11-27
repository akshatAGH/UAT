/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.exception;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class MissingValueExceptionHandler {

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
}
