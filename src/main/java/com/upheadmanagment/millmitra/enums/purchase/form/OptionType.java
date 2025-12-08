/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.purchase.form;

import lombok.Getter;
import org.springframework.util.StringUtils;

@Getter
public enum OptionType {
    NONE, TEXT, BOOLEAN, NUMBER, DECIMAL;

    public static OptionType getNotContains(String optionType) {
        if (!StringUtils.hasLength(optionType)) {
            return TEXT;
        }
        for (OptionType type : OptionType.values()) {
            if (type.name().equalsIgnoreCase(optionType)) {
                return type;
            }
        }
        return TEXT;
    }
}
