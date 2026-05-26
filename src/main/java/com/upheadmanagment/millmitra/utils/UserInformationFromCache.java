/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Utility class for caching user information.
 * This class provides methods to load users into cache and retrieve them from cache.
 */
@Slf4j
@Component
public class UserInformationFromCache {
    @Autowired
    private UserRepo userRepository;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Loads all users into cache at startup.
     * This method is called after the bean is constructed.
     */
    @PostConstruct
    public void loadUsersIntoCache() {
        log.info("Loading all users into cache at startup...");
        List<User> users = userRepository.findAllByDeletedFalse();
        users.forEach(this::cacheUser);
        log.info("Loaded {} users into cache.", users.size());
    }

    /**
     * Caches a user object.
     * This method is called to cache a user object.
     *
     * @param user The user object to cache.
     * @return The cached user object.
     */
    // Use positional args to avoid reliance on compiled parameter names
    @CachePut(value = "userCache", key = "#root.args[0].username")
    public User cacheUser(User user) {
        // log.info("Caching user: {}", user.getUsername());
        return user;
    }

    /**
     * Retrieves a user from cache based on the provided username.
     * If the user is not found in cache, it fetches it from the repository.
     *
     * @param username The username of the user to retrieve.
     * @return The user object.
     */
    @Cacheable(value = "userCache", key = "#root.args[0]")
    public User getUserFromCache(String username) {
        return userRepository.findByUsernameAndDeletedFalse(username).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message")));
    }
}
