/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.purchase;

import lombok.Getter;

public class SaudaTermEnums {

    public enum Weightment {
        GROSS,
        NET
    }

    public enum FinalWeightment {
        MILL_WEIGHT,
        PARTY_WEIGHT
    }

    @Getter
    public enum PaymentTerm {
        SEVEN_DAYS("1% CD"),
        THIRTY_DAYS("No CD"),
        ADVANCE("Advance"),
        FIVE_DAYS("No CD"),
        FORTY_DAYS("No CD");

        private final String description;

        PaymentTerm(String description) {
            this.description = description;
        }
    }

    public enum Packing {
        JUTE_BAGS,
        PP_BAGS
    }

    public enum Freight {
        FOR,
        EX_WAREHOUSE
    }
}
