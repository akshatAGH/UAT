/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import java.math.BigDecimal;

/**
 * InwardWeight
 *
 * @author SUNIT MAL
 * @since 14-07-25
 */
public record InwardWeightSummery(
        Long stateId,
        BigDecimal netWeight
) {
    public InwardWeightSummery(Long stateId, BigDecimal netWeight) {
        this.stateId = stateId;
        this.netWeight = netWeight != null ? netWeight : BigDecimal.ZERO;
    }
}
