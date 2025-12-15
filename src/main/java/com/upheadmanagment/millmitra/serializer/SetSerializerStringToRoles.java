/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import com.upheadmanagment.millmitra.enums.auth.Roles;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class is used to serialize a comma-separated String to a Set of String.
 * It is useful for converting role lists in string format to a proper Set.
 */
@Component
public class SetSerializerStringToRoles {

    /**
     * Converts a comma-separated String of roles to a Set of Strings.
     *
     * @param roles the comma-separated String of roles
     * @return a Set of Strings representing the roles
     */
    public static Set<Roles> convert(String roles) {
        if (roles == null || roles.isEmpty()) {
            return Collections.emptySet();
        }
        return Arrays.stream(roles.split(","))
                .filter(r -> Roles.isRoleContains(r.trim()))
                .map(r -> Roles.valueOf(r.trim()))
                .collect(Collectors.toSet());
    }
}
