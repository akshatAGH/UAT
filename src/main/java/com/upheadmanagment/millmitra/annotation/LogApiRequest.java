/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.annotation;

import java.lang.annotation.*;

/**
 * Custom annotation to log API requests.
 *
 * <p>This annotation can be applied to methods to enable logging of API requests
 * and responses. It is processed by an aspect (e.g., LogApiRequestAspect) to capture
 * details such as request type, headers, body, and response data.</p>
 *
 * <p>Usage example:</p>
 * <pre>
 * {@code
 * @LogApiRequest(type = "CUSTOM_TYPE")
 * public ResponseEntity<?> someApiMethod() {
 *     // Method implementation
 * }
 * }
 * </pre>
 *
 * <p>Attributes:</p>
 * <ul>
 *   <li><b>type</b>: Specifies the type of the API call. Default is "API_CALL".</li>
 * </ul>
 *
 * <p>Retention policy is set to RUNTIME, so the annotation is available at runtime
 * for reflection. It can only be applied to methods.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface LogApiRequest {
    String type() default "API_CALL";  // Default type
}