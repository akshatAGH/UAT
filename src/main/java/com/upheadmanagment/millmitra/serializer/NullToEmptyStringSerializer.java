/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import java.util.Objects;

/**
 * NullToEmptyStringSerializer
 *
 * @author SUNIT MAL
 * @since 12-03-26
 */
public class NullToEmptyStringSerializer extends com.fasterxml.jackson.databind.JsonSerializer<String> {
    @Override
    public void serialize(String value, com.fasterxml.jackson.core.JsonGenerator gen, com.fasterxml.jackson.databind.SerializerProvider serializers) throws java.io.IOException {
        gen.writeString(Objects.requireNonNullElse(value, ""));
    }
}
