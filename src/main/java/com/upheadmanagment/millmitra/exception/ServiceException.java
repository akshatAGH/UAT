/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

/**
 * Base exception class for service-related errors.
 * This class serves as a parent for all custom exceptions in the application.
 * It extends the {@link Exception} class to provide a foundation for more specific exceptions.
 */
public class ServiceException extends Exception {

    /**
     * Constructs a new ServiceException with the specified detail message.
     *
     * @param message the detail message explaining the reason for the exception
     */
    public ServiceException(String message) {
        super(message);
    }
}