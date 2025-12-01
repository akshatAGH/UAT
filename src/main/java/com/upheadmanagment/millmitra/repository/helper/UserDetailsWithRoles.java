/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.serializer.SetSerializerStringToRoles;

import java.util.Set;

/**
 * A record that represents user details along with their associated roles.
 * This record is immutable and provides a concise way to store and access user information.
 *
 * @param id       the unique identifier of the user
 * @param username the username of the user
 * @param email    the email address of the user
 * @param fullName the full name of the user
 * @param roles    the set of roles assigned to the user
 */
public record UserDetailsWithRoles(
        Long id,
        String username,
        String email,
        String fullName,
        Set<Roles> roles
) {
    /**
     * Constructs a new {@code UserDetailsWithRoles} instance by combining the first name
     * and last name into a full name.
     *
     * @param id        the unique identifier of the user
     * @param email     the email address of the user
     * @param firstName the first name of the user
     * @param lastname  the last name of the user
     * @param userName  the username of the user
     * @param roles     the set of roles assigned to the user
     */
    public UserDetailsWithRoles(Long id, String email, String firstName, String lastname, String userName, String roles) {
        this(id, userName, email, firstName + " " + lastname, SetSerializerStringToRoles.convert(roles));
    }
}