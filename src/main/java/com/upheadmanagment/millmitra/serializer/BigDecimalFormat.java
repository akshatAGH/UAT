/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.serializer;

import java.math.BigDecimal;

/**
 * Utility class for formatting BigDecimal values.
 * This class provides a method to format BigDecimal values by stripping trailing zeros
 * and converting them to a string representation.
 */
public class BigDecimalFormat {
    /**
     * Formats a BigDecimal value by stripping trailing zeros and converting it to a string.
     *
     * @param value the BigDecimal value to format
     * @return the formatted string representation of the BigDecimal value
     */
    public static String format(BigDecimal value) {
        if (value == null) return "0";

        // Strip trailing zeros and check if there's a decimal part
        BigDecimal strippedValue = value.stripTrailingZeros();
        return strippedValue.scale() > 0 ? strippedValue.toPlainString() : strippedValue.toBigInteger().toString();
    }
}
