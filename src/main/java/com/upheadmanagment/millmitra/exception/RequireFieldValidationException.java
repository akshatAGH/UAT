/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Exception thrown when a required field is missing or invalid in a request.
 * Extends {@link ServiceException} to provide a specific error for missing or invalid request.
 * Typically results in a 400 Bad Request response.
 */
public class RequireFieldValidationException extends RuntimeException {

    /**
     * Constructs a new RequireFieldValidationException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public RequireFieldValidationException(String message) {
        super(message);
    }
}
