/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for Daily Wheat Price operations.
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DailyWheatPriceDTO extends BaseDTO {

    /**
     * The date for which this wheat price is applicable.
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate priceDate;

    /**
     * Mill ID for which this price is set.
     */
    private Long millId;

    /**
     * Wheat price per quintal.
     */
    private BigDecimal pricePerQuintal;

    /**
     * Source of the price (MANUAL or BHAAV_BOOK).
     */
    private String priceSource;

    /**
     * Reference to BhaavBook ID if price was fetched from BhaavBook.
     */
    private Long bhaavBookId;

    /**
     * Flag indicating if this price was fetched from BhaavBook as fallback.
     */
    private Boolean isFallback;
}

