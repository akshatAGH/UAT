/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.IOException;
import java.util.Map;

/**
 * JPA converter that serialises a {@code Map<Integer, Long>} (hour-of-day → usage count)
 * to a JSON string for storage in a {@code TEXT} column and back.
 *
 * @author Uphead Management
 * @since 1.0
 */
@Converter
public class MapSerializerIntegerAndLong implements AttributeConverter<Map<Integer, Long>, String> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(Map<Integer, Long> attribute) {
        if (attribute == null) return null;
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert Map<Integer,Long> to JSON", e);
        }
    }

    @Override
    public Map<Integer, Long> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) return null;
        try {
            return objectMapper.readValue(dbData, new TypeReference<Map<Integer, Long>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Failed to convert JSON to Map<Integer,Long>", e);
        }
    }
}

