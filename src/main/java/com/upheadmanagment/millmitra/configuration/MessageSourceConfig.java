/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;

@Configuration
public class MessageSourceConfig {

    /**
     * Creates a MessageSource bean for internationalization (i18n).
     * This bean is used to load messages from properties files based on the user's locale.
     *
     * @return an instance of MessageSource
     */
    @Bean
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames("messages"); // The base name of the properties files
        messageSource.setDefaultEncoding("UTF-8"); // To support UTF-8 characters (Hindi)
        return messageSource;
    }
}
