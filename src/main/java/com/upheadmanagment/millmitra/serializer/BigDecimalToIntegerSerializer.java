/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Custom serializer for BigDecimal values.
 * This serializer converts BigDecimal values to integers by truncating the decimal part.
 */
public class BigDecimalToIntegerSerializer extends StdSerializer<BigDecimal> {

    /**
     * Default constructor for BigDecimalToIntegerSerializer.
     */
    public BigDecimalToIntegerSerializer() {
        super(BigDecimal.class);
    }

    /**
     * Serializes a BigDecimal value to JSON as an integer.
     *
     * @param value    the BigDecimal value to serialize
     * @param gen      the JsonGenerator used to write the JSON output
     * @param provider the SerializerProvider that can be used to get serializers for other types
     * @throws IOException if an I/O error occurs during serialization
     */
    @Override
    public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        gen.writeNumber(value.intValue());
    }
}

