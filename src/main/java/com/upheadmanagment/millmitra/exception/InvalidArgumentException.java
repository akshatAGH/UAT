/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Exception thrown when an invalid argument is provided to a service or method.
 * Extends {@link ServiceException} to provide a specific error for invalid arguments.
 * Typically results in a 400 Bad Request response.
 */
public class InvalidArgumentException extends ServiceException {

    /**
     * Constructs a new InvalidArgumentException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public InvalidArgumentException(String message) {
        super(message);
    }

}