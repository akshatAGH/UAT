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
        TEN_DAYS("1% CD"),
        THREE_TO_FOUR_DAYS("2% CD"),
        TWENTY_ONE_DAYS("No CD"),
        FORTY_DAYS("No CD");

        private final String description;

        PaymentTerm(String description) {
            this.description = description;
        }

        /** Cash discount (CD) percentage for payment advice and Tally voucher preview. */
        public int getCashDiscountPercent() {
            return switch (this) {
                case SEVEN_DAYS, TEN_DAYS -> 1;
                case THREE_TO_FOUR_DAYS -> 2;
                default -> 0;
            };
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
