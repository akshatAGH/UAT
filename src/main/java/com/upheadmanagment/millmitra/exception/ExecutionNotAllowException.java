/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Exception thrown when an operation is not allowed to execute.
 * Extends {@link ServiceException} to provide a specific error for forbidden executions.
 * It returns a 405-status code with the message provided.
 */
public class ExecutionNotAllowException extends ServiceException {

    /**
     * Constructs a new ExecutionNotAllowException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public ExecutionNotAllowException(String message) {
        super(message);
    }

}
