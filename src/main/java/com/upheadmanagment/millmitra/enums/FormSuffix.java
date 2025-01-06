/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums;

public enum FormSuffix {
    PERCENTAGE("%"), AMOUNT("₹"), QUANTITY_KILOGRAM("Kg"),QUANTITY_GRAM("g"), QUANTITY_BAG("bags"), UNIT("per unit"), LIQUID_MILLILITER("ml"), LIQUID_LITER("l") ,PER_QUINTAL("per quintal"), PER_BAG("per bag"),NONE("");

    private final String formSuffix;

    FormSuffix(String formSuffix) {
        this.formSuffix = formSuffix;
    }

    public String getValue() {
        return formSuffix;
    }
}
