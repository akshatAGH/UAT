/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.repository.UserRepo;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class UserInformationFromCache {
    @Autowired
    private UserRepo userRepository;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostConstruct
    public void loadUsersIntoCache() {
        log.info("Loading all users into cache at startup...");
        List<User> users = userRepository.findAllByDeletedFalse();
        users.forEach(this::cacheUser);
        log.info("Loaded {} users into cache.", users.size());
    }

    @CachePut(value = "userCache", key = "#user.username")
    public User cacheUser(User user) {
        // log.info("Caching user: {}", user.getUsername());
        return user;
    }

    @Cacheable(value = "userCache", key = "#username")
    public User getUserFromCache(String username) {
        return userRepository.findByUsernameAndDeletedFalse(username).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UserService.user.EntityNotFoundException.message")));
    }
}
