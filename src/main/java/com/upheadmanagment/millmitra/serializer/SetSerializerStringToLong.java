/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class is used to serialize a Set of String to a Set of Long.
 * It is used in the UserForSchedule interface to convert the millIds from String to Long.
 */
@Component
public class SetSerializerStringToLong {

    /**
     * Converts a comma-separated String of mill IDs to a Set of Long.
     *
     * @param millIds the comma-separated String of mill IDs
     * @return a Set of Long representing the mill IDs
     */
    public static Set<Long> convert(String millIds) {
        if (millIds == null || millIds.isEmpty()) {
            return Collections.emptySet();
        }
        return Arrays.stream(millIds.split(","))
                .map(Long::parseLong)
                .collect(Collectors.toSet());
    }
}
