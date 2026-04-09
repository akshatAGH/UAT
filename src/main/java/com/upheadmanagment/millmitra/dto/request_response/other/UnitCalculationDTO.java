/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.other;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Dual-purpose DTO for the unit calculation endpoint.
 *
 * <p><b>Request:</b> Send {@code productBagMappingId} plus <em>at least one</em> of
 * {@code quantityInBags} / {@code quantityInQuintal} and/or
 * {@code pricePerBag} / {@code pricePerQuintal}.
 *
 * <p><b>Response:</b> All four values are populated — missing ones are auto-calculated
 * via {@link com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper}.
 *
 * <p>bagWeight and noPerUnit are read-only fields returned for UI reference.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitCalculationDTO {

    /** ID of the {@code ProductBagMapping} record that drives the conversion factors. */
    private Long productBagMappingId;

    // ── Quantity inputs (send one; the other is calculated) ──────────────────

    /** Quantity in bags (client input). Auto-filled when only quintal is supplied. */
    private BigDecimal quantityInBags;

    /** Quantity in quintal. Auto-calculated from bags when only bags are supplied. */
    private BigDecimal quantityInQuintal;

    // ── Price inputs (send one; the other is calculated) ─────────────────────

    /** Unit price per bag (client input). Auto-filled when only quintal price is supplied. */
    private BigDecimal pricePerBag;

    /** Unit price per quintal. Auto-calculated from bag price when only bag price is supplied. */
    private BigDecimal pricePerQuintal;

    // ── Conversion factors (read-only, returned for UI reference) ────────────

    /** Bag weight in KG, sourced from {@code ProductBagMapping}. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal bagWeight;

    /** Number of units per bag, sourced from {@code ProductBagMapping}. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal noPerUnit;
}

