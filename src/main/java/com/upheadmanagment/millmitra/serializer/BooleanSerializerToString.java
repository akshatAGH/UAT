/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Custom serializer for Boolean values.
 * This serializer converts Boolean values to JSON strings and vice versa.
 */
@Converter
public class BooleanSerializerToString implements AttributeConverter<Boolean, String> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Converts a Boolean attribute to a JSON string for storage in the database.
     *
     * @param attribute the Boolean attribute to convert
     * @return the JSON string representation of the Boolean attribute
     */
    @Override
    public String convertToDatabaseColumn(Boolean attribute) {
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (Exception e) {
            throw new IllegalArgumentException("Error converting Boolean to JSON", e);
        }
    }

    /**
     * Converts a JSON string from the database back to a Boolean attribute.
     *
     * @param dbData the JSON string from the database
     * @return the Boolean attribute represented by the JSON string
     */
    @Override
    public Boolean convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return false;
        }
        try {
            return objectMapper.readValue(dbData, Boolean.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Error converting JSON to Boolean", e);
        }
    }
}
