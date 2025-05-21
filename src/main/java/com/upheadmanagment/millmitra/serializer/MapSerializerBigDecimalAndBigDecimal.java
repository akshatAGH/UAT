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
 * Custom serializer for Map<BigDecimal, BigDecimal> values.
 * This serializer converts Map<BigDecimal, BigDecimal> values to JSON strings and vice versa.
 */
@Converter
public class MapSerializerBigDecimalAndBigDecimal implements AttributeConverter<Map<BigDecimal, BigDecimal>, String> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Converts a Map<BigDecimal, BigDecimal> attribute to a JSON string for storage in the database.
     *
     * @param attribute the Map<BigDecimal, BigDecimal> attribute to convert
     * @return the JSON string representation of the Map<BigDecimal, BigDecimal> attribute
     */
    @Override
    public String convertToDatabaseColumn(Map<BigDecimal, BigDecimal> attribute) {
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
     * Converts a JSON string from the database back to a Map<BigDecimal, BigDecimal> attribute.
     *
     * @param dbData the JSON string from the database
     * @return the Map<BigDecimal, BigDecimal> attribute represented by the JSON string
     */
    @Override
    public Map<BigDecimal, BigDecimal> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            Map<String, BigDecimal> tempMap = objectMapper.readValue(dbData, new TypeReference<Map<String, BigDecimal>>() {
            });
            // Convert keys from String to BigDecimal
            return tempMap.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> new BigDecimal(e.getKey()), // Corrected key conversion
                            Map.Entry::getValue
                    ));
        } catch (IOException e) {
            throw new RuntimeException("Failed to convert JSON string to map", e);
        }
    }
}
