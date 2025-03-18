/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.repository.StateRepo;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

@Component
public class StateInformationFromCache {

    private final StateRepo stateRepo;

    public StateInformationFromCache(StateRepo stateRepo) {
        this.stateRepo = stateRepo;
    }

    @Cacheable(value = "state", key = "#id")
    public State getStateFromCache(Long id) {
        return stateRepo.findById(id)
                .orElse(State.builder().build());
    }
}
