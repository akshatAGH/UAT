/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Represents a custom exception for application-specific errors.
 * This exception is used to indicate issues that are specific to the application's business logic.
 * It extends the {@link ServiceException} class, which is a more general exception for service-related errors.
 * It returns a 500-status code with the message provided.
 */
public class AppException extends ServiceException {

    /**
     * Constructs a new AppException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public AppException(String message) {
        super(message);
    }
}