/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.List;

/**
 * Stores POD image URLs as a JSON string array.
 * Reads legacy single-URL plain text values as a one-element list.
 */
@Converter
public class PodImageUrlsSerializer implements AttributeConverter<List<String>, String> {

    private final ListSerializerString listSerializer = new ListSerializerString();

    @Override
    public String convertToDatabaseColumn(List<String> attribute) {
        return listSerializer.convertToDatabaseColumn(attribute);
    }

    @Override
    public List<String> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        String trimmed = dbData.trim();
        if (trimmed.startsWith("[")) {
            return listSerializer.convertToEntityAttribute(dbData);
        }
        return List.of(trimmed);
    }
}
