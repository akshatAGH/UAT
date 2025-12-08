/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.purchase.form;

import java.util.HashMap;
import java.util.Map;

public enum ArithmeticOperation {

    NONE(""),
    ADDITION("+"),
    SUBTRACTION("-"),
    MULTIPLICATION("*"),
    DIVISION("/");

    private static final Map<String, ArithmeticOperation> OPERATION_MAP = new HashMap<>();

    static {
        for (ArithmeticOperation op : values()) {
            OPERATION_MAP.put(op.operation, op);
        }
    }

    private final String operation;

    ArithmeticOperation(String operation) {
        this.operation = operation;
    }

    // Global static method to get enum by symbol
    public static ArithmeticOperation fromSymbol(String symbol) {
        return OPERATION_MAP.getOrDefault(symbol, NONE);
    }

    public String getValue() {
        return operation;
    }
}
