/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.enums;

import lombok.Getter;

@Getter
public enum Separator {
    NONE(""), SPACE(" "), COLON(":"), DASH("-"), UNDERSCORE("_"), SLASH("/"), BACKSLASH("\\"), DOT(".");

    private final String separator;

    Separator(String separator) {
        this.separator = separator;
    }

    public String getValue() {
        return separator;
    }
}
