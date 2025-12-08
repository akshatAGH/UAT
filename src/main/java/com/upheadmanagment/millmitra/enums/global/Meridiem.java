/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.global;

public enum Meridiem {
    AM("पूर्वाह्न (पू.)"),
    PM("अपराह्न (अ.)");

    private final String meridiem;

    Meridiem(String meridiem) {
        this.meridiem = meridiem;
    }

    public String getValue() {
        return meridiem;
    }
}
