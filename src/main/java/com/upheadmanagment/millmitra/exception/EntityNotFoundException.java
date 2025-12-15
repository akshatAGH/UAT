/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Represents a custom exception for application-specific errors.
 * This exception is used to indicate issues that are specific to the entity not present which is requested.
 * It extends the {@link ServiceException} class, which is a more general exception for service-related errors.
 * It returns a 404-status code with the message provided.
 */
public class EntityNotFoundException extends ServiceException {

    /**
     * Constructs a new EntityNotFoundException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public EntityNotFoundException(String message) {
        super(message);
    }

}
