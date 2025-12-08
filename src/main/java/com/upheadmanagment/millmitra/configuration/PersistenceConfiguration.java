/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.security.audit.AuditorAwareImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Configuration class for JPA persistence.
 * This class enables JPA repositories and auditing.
 */
@Configuration
@EnableJpaRepositories("com.upheadmanagment.millmitra")
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class PersistenceConfiguration {

    /**
     * Creates an AuditorAware bean for JPA auditing.
     * This bean is used to provide the current auditor (user) for auditing purposes.
     *
     * @return an instance of AuditorAwareImpl
     */
    @Bean
    AuditorAware<Long> auditorAware() {
        return new AuditorAwareImpl();
    }

}