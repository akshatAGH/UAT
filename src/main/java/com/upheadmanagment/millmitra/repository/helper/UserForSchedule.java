/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import com.upheadmanagment.millmitra.serializer.SetSerializerStringToLong;

import java.util.Set;
        
/**
 * A record that represents a user for scheduling purposes.
 *
 * @param email   the email of the user
 * @param millIds the set of mill IDs associated with the user
 */
public record UserForSchedule(
        String email,
        Set<Long> millIds
) {
    /**
     * Constructs a new UserForSchedule instance.
     *
     * @param email      the email of the user
     * @param millIdsRaw the raw string of mill IDs to be converted
     */
    public UserForSchedule(String email, String millIdsRaw) {
        this(email, SetSerializerStringToLong.convert(millIdsRaw));
    }
}