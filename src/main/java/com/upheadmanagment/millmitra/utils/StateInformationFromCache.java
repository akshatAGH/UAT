/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * Utility class for retrieving state information from cache.
 * This class provides a method to get state information based on the provided ID.
 */
@Component
public class StateInformationFromCache {

    private final StateRepo stateRepo;

    /**
     * Constructor for StateInformationFromCache.
     *
     * @param stateRepo The repository to access state information.
     */
    public StateInformationFromCache(StateRepo stateRepo) {
        this.stateRepo = stateRepo;
    }

    /**
     * Retrieves state information from the cache based on the provided ID.
     * If the state is not found in the cache, it fetches it from the repository.
     *
     * @param id The ID of the state to retrieve.
     * @return The state information.
     */
    // Use positional argument reference to avoid reliance on compiled parameter names
    // (avoids IllegalArgumentException when code was not compiled with -parameters)
    @Cacheable(value = "state", key = "#root.args[0]")
    public State getStateFromCache(Long id) {
        return stateRepo.findById(id)
                .orElse(State.builder().build());
    }
}
