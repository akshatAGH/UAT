/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Custom exception class for unauthorized user actions.
 * Extends the ServiceException class to provide additional context for user authorization errors.
 * Represents an exception thrown when a user is not allowed to perform a specific action.
 * This exception is used to indicate authorization issues in the application.
 */
public class UserNotAllowException extends ServiceException {

    /**
     * Constructs a new UserNotAllowException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public UserNotAllowException(String message) {
        super(message);
    }

}