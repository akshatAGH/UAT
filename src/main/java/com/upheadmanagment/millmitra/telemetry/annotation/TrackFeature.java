/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.annotation;

import java.lang.annotation.*;

/**
 * Marks a controller method for automatic feature usage tracking.
 *
 * <p>When applied to a method, the {@link com.upheadmanagment.millmitra.telemetry.aspect.FeatureUsageAspect}
 * will intercept calls to that method, measure execution time, capture success/failure status,
 * and asynchronously persist a {@code FeatureUsageLog} record.</p>
 *
 * <p>Usage example:</p>
 * <pre>{@code
 * @TrackFeature("SAUDA_CREATE")
 * @PostMapping("/create")
 * public ResponseEntity<?> createSauda(...) { ... }
 * }</pre>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface TrackFeature {
    /**
     * A unique identifier for the feature being tracked (e.g., "SAUDA_CREATE", "QC_SUBMIT").
     */
    String value();
}

