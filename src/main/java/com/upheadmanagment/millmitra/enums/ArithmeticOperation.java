/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums;

public enum ArithmeticOperation {

    NONE(""),
    ADDITION("+"),
    SUBTRACTION("-"),
    MULTIPLICATION("*"),
    DIVISION("/");

    private final String operation;

    ArithmeticOperation(String operation) {
        this.operation = operation;
    }

    public String getValue() {
        return operation;
    }
}
