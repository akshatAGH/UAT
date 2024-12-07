/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.enums;

import lombok.Getter;

import java.util.Locale;

@Getter
public enum Language {
    ENGLISH(Locale.ENGLISH),
    HINDI(new Locale("hi"));

    private final Locale locale;

    Language(Locale locale) {
        this.locale = locale;
    }

    // Method to get Language enum from string (e.g., "ENGLISH" or "HINDI")
    public static Language fromString(String language) {
        if (language != null) {
            for (Language lang : Language.values()) {
                if (language.equalsIgnoreCase(lang.name())) {
                    return lang;
                }
            }
        }
        return ENGLISH; // Default to English if the language is not found or invalid
    }
}
