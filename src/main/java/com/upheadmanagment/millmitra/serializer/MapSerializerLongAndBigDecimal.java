/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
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
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A JPA attribute converter that converts a Map<Long, BigDecimal> to a JSON string and vice versa.
 * This is used for persisting the map in the database as a JSON string.
 */
@Converter
public class MapSerializerLongAndBigDecimal implements AttributeConverter<Map<Long, BigDecimal>, String> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Converts a Map<Long, BigDecimal> to a JSON string for database storage.
     *
     * @param attribute the map to convert
     * @return the JSON string representation of the map
     */
    @Override
    public String convertToDatabaseColumn(Map<Long, BigDecimal> attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert map to JSON string", e);
        }
    }

    /**
     * Converts a JSON string from the database back to a Map<Long, BigDecimal>.
     *
     * @param dbData the JSON string to convert
     * @return the map representation of the JSON string
     */
    @Override
    public Map<Long, BigDecimal> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            Map<String, BigDecimal> tempMap = objectMapper.readValue(dbData, new TypeReference<Map<String, BigDecimal>>() {
            });
            // Convert keys from String to Long
            return tempMap.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> Long.parseLong(e.getKey()),
                            Map.Entry::getValue
                    ));
        } catch (IOException e) {
            throw new RuntimeException("Failed to convert JSON string to map", e);
        }
    }
}