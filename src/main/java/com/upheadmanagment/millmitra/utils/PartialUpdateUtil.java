/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Component
public class PartialUpdateUtil {

    /**
     * Updates a field if the provided value isn't null.
     *
     * @param newValue The new value to set.
     * @param updater  A Consumer that updates the target field.
     * @param <T>      The type of the value.
     */
    public static <T> void updateIfNotNull(T newValue, Consumer<T> updater) {
        if (newValue != null) {
            updater.accept(newValue);
        }
    }

    /**
     * Updates a boolean field if the provided value isn't null.
     *
     * @param newValue The new value to set.
     * @param updater  A Consumer that updates the target field.
     */
    public static void updateBooleanIfNotNull(Boolean newValue, Consumer<Boolean> updater) {
        if (newValue != null) {
            updater.accept(newValue);
        }
    }
}
