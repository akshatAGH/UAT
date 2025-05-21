/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Custom serializer for BigDecimal values.
 * This serializer converts BigDecimal values to double with a specific scale.
 */
@Slf4j
public class BigDecimalToDoubleSerializer extends JsonSerializer<BigDecimal> {

    /**
     * Serializes a BigDecimal value to JSON.
     *
     * @param value       the BigDecimal value to serialize
     * @param gen         the JsonGenerator used to write the JSON output
     * @param serializers the SerializerProvider that can be used to get serializers for other types
     * @throws IOException if an I/O error occurs during serialization
     */
    @Override
    public void serialize(BigDecimal value,
                          JsonGenerator gen,
                          SerializerProvider serializers) throws IOException {

//        if (value == null) {
//            gen.writeNull();
//        } else {
//            BigDecimal stripped = value.stripTrailingZeros();
//            if (stripped.scale() < 1) {
//                log.info("Stripped {}", stripped.toPlainString());
//                gen.writeNumber(Double.parseDouble(stripped.toPlainString()));
//            } else {
//                gen.writeNumber(value.doubleValue());
//            }
//        }
        gen.writeNumber(value.setScale(2, RoundingMode.HALF_UP));
    }
}
