/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Represents an exception thrown when a required HTTP header is missing.
 * This exception is used to indicate issues related to missing headers in HTTP requests.
 * Typically results in a 400 Bad Request response.
 */
public class MissingHeaderException extends ServiceException {

    /**
     * Constructs a new MissingHeaderException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public MissingHeaderException(String message) {
        super(message);
    }
}