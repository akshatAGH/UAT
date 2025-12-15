/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;

/**
 * YearlyDeal
 *
 * @author SUNIT MAL
 * @since 10-12-25
 */
public record YearlyDeal(
        InboundDetails inboundDetails,
        SaudaBook saudaBook,
        SaudaTerm saudaTerm,
        Shipment shipment
) {
    public YearlyDeal(InboundDetails inboundDetails, SaudaBook saudaBook, SaudaTerm saudaTerm, Shipment shipment) {
        this.shipment = shipment;
        this.inboundDetails = inboundDetails;
        this.saudaBook = saudaBook;
        this.saudaTerm = saudaTerm;
    }
}
