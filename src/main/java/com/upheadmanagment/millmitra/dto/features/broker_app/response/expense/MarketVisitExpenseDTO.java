/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarketVisitExpenseDTO {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime checkInTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime checkOutTime;

    /** Total hours spent at the market (e.g., "8.30 HRS") */
    private String marketHours;

    private String visitHours;

    /** Name(s) of the market(s) visited (e.g., "JHUNSI/HANUMANGANJ/SAIDABAD") */
//    private String marketVisited;
    private RoutesResponse route;

    /** Mode of travel used (e.g., "TWO WHEELER") */
    private String modeOfTravel;

    /** Distance travelled in kilometres */
    private Integer kms;

    /** Reimbursement rate per kilometre (derived as total ÷ kms) */
    private BigDecimal ratePerKm;

    /** Travel reimbursement total = sum of all expense amounts for the day */
    private BigDecimal total;

    /** Daily Allowance (DA) for the visit */
    private BigDecimal dailyAllowance;

    /** Grand total for the day = total + dailyAllowance */
    private BigDecimal grandTotal;
}