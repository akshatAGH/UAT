/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

/**
 * JPA {@link AttributeConverter} that serialises a {@code Map<String, QCDynamicField>}
 * to/from a JSON column in the database.
 *
 * <p>Null maps are stored as SQL {@code NULL}; empty maps are stored as {@code "{}"}.
 * On read, SQL {@code NULL} or a blank string returns an empty (unmodifiable) map so
 * that callers never receive a raw {@code null} reference.
 *
 * @see QCDynamicField
 */
@Slf4j
@Converter
public class MapSerializerStringWithQCDynamicField implements AttributeConverter<Map<String, QCDynamicField>, String> {

    /**
     * Shared, thread-safe {@link ObjectMapper} configured for safe forward-compatibility:
     * <ul>
     *   <li>{@code FAIL_ON_UNKNOWN_PROPERTIES = false} – extra JSON keys are ignored.</li>
     *   <li>{@code FAIL_ON_EMPTY_BEANS = false} – empty POJOs serialise to {@code {}}.</li>
     *   <li>{@code USE_BIG_DECIMAL_FOR_FLOATS = true} – preserves precision of {@code BigDecimal} fields.</li>
     * </ul>
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, true)
            .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

    private static final TypeReference<Map<String, QCDynamicField>> TYPE_REF =
            new TypeReference<>() {};

    // -------------------------------------------------------------------------
    // Write path: entity → database column
    // -------------------------------------------------------------------------

    /**
     * Converts a {@code Map<String, QCDynamicField>} to its JSON string representation
     * for database storage.
     *
     * @param attribute the map to serialise; {@code null} maps are stored as SQL {@code NULL}
     * @return JSON string, or {@code null} when the attribute is {@code null}
     * @throws IllegalArgumentException if the map cannot be serialised to JSON
     */
    @Override
    public String convertToDatabaseColumn(Map<String, QCDynamicField> attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            String json = OBJECT_MAPPER.writeValueAsString(attribute);
            log.debug("Serialised QCDynamicField map ({} entries) to JSON column", attribute.size());
            return json;
        } catch (JsonProcessingException e) {
            log.error("Failed to serialise Map<String, QCDynamicField> to JSON. Map keys: {}. Cause: {}",
                    attribute.keySet(), e.getMessage(), e);
            throw new IllegalArgumentException(
                    "Cannot serialise QCDynamicField map to JSON. Keys present: " + attribute.keySet(), e);
        }
    }

    // -------------------------------------------------------------------------
    // Read path: database column → entity
    // -------------------------------------------------------------------------

    /**
     * Converts a JSON string from the database back to a {@code Map<String, QCDynamicField>}.
     *
     * <p>Handles the following edge-cases gracefully:
     * <ul>
     *   <li>{@code null} column value → returns an empty unmodifiable map.</li>
     *   <li>Blank / whitespace-only string → returns an empty unmodifiable map.</li>
     *   <li>JSON literal {@code "null"} → returns an empty unmodifiable map.</li>
     *   <li>Malformed JSON → logs the offending value and throws {@link IllegalStateException}.</li>
     * </ul>
     *
     * @param dbData the JSON string stored in the database column
     * @return a {@code Map<String, QCDynamicField>}; never {@code null}
     * @throws IllegalStateException if {@code dbData} is not valid JSON
     */
    @Override
    public Map<String, QCDynamicField> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank() || "null".equalsIgnoreCase(dbData.trim())) {
            return Collections.emptyMap();
        }
        try {
            Map<String, QCDynamicField> result = OBJECT_MAPPER.readValue(dbData, TYPE_REF);
            if (result == null) {
                log.warn("JSON column deserialised to null for QCDynamicField map; returning empty map. Raw value: [{}]", dbData);
                return Collections.emptyMap();
            }
            log.debug("Deserialised JSON column to QCDynamicField map ({} entries)", result.size());
            return result;
        } catch (IOException e) {
            String preview = dbData.length() > 200 ? dbData.substring(0, 200) + "…" : dbData;
            log.error("Failed to deserialise JSON column to Map<String, QCDynamicField>. " +
                    "Raw DB value (first 200 chars): [{}]. Cause: {}", preview, e.getMessage(), e);
            throw new IllegalStateException(
                    "Cannot deserialise JSON column to QCDynamicField map. " +
                    "Raw value (first 200 chars): [" + preview + "]", e);
        }
    }
}

