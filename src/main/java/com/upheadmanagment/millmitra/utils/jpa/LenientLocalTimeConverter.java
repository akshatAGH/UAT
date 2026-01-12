/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.utils.jpa;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.sql.Time;
import java.time.LocalTime;

/**
 * Lenient converter for SQL TIME <-> LocalTime.
 * <p>
 * Why:
 * Sometimes the underlying JDBC driver/DB can return a {@link java.sql.Time} instance with
 * a negative nanosecond part (or other invalid values). Hibernate then fails while wrapping
 * it into {@link LocalTime}.
 * <p>
 * This converter normalizes/clamps the values into a valid time-of-day.
 * <p>
 * Note: This doesn't "fix" the bad data in DB; it prevents runtime crashes and keeps
 * API responses working. You should still clean/normalize the TIME columns.
 */
@Converter(autoApply = false)
public class LenientLocalTimeConverter implements AttributeConverter<LocalTime, Time> {

    @Override
    public Time convertToDatabaseColumn(LocalTime attribute) {
        if (attribute == null) {
            return null;
        }
        // Store without nanos to avoid precision issues.
        return Time.valueOf(attribute.withNano(0));
    }

    @Override
    public LocalTime convertToEntityAttribute(Time dbData) {
        if (dbData == null) {
            return null;
        }

        try {
            LocalTime time = dbData.toLocalTime();
            // Defensive: ensure nano is within range and non-negative.
            int nano = time.getNano();
            if (nano < 0) {
                time = time.withNano(0);
            }
            return time;
        } catch (RuntimeException ex) {
            // Last-resort fallback.
            return LocalTime.MIDNIGHT;
        }
    }
}

