/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.purchase.form;

public enum FormSuffix {
    AMOUNT("₹"), LIQUID_LITER("l"), LIQUID_MILLILITER("ml"), NONE(""), PERCENTAGE("%"), PER_BAG("per bag"), PER_QUINTAL("per quintal"), QUANTITY_BAG("bags"), QUANTITY_GRAM("g"), QUANTITY_KILOGRAM("Kg"), UNIT("per unit");

    private final String formSuffix;

    FormSuffix(String formSuffix) {
        this.formSuffix = formSuffix;
    }

    public String getValue() {
        return formSuffix;
    }
}
