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
import java.util.List;

/**
 * Custom serializer for List<Long> values.
 * This serializer converts List<Long> values to JSON strings and vice versa.
 */
@Converter
public class ListSerializerLong implements AttributeConverter<List<Long>, String> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Converts a List<Long> attribute to a JSON string for storage in the database.
     *
     * @param attribute the List<Long> attribute to convert
     * @return the JSON string representation of the List<Long> attribute
     */
    @Override
    public String convertToDatabaseColumn(List<Long> attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert list to JSON string", e);
        }
    }

    /**
     * Converts a JSON string from the database back to a List<Long> attribute.
     *
     * @param dbData the JSON string from the database
     * @return the List<Long> attribute represented by the JSON string
     */
    @Override
    public List<Long> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(dbData, new TypeReference<List<Long>>() {
            });
        } catch (IOException e) {
            throw new RuntimeException("Failed to convert JSON string to list", e);
        }
    }
}
