/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.fasterxml.jackson.annotation.JsonFormat;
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
    private String marketVisited;

    /** Mode of travel used (e.g., "TWO WHEELER") */
    private String modeOfTravel;

    /** Distance travelled in kilometres */
    private Integer kms;

    /** Reimbursement rate per kilometre */
    private BigDecimal ratePerKm;

    /** Travel reimbursement total  =  kms × ratePerKm */
    private BigDecimal total;

    /** Daily Allowance (DA) for the visit */
    private BigDecimal dailyAllowance;

    /** Grand total for the day  =  total + dailyAllowance */
    private BigDecimal grandTotal;
}

// Helper: Distance calculation using coordinates
//private BigDecimal calculateDistance(List<Visit> visits) {
//    double totalDistance = 0;
//    Double[] previousCoords = null;
//
//    for (Visit visit : visits) {
//        if (previousCoords != null) {
//            totalDistance += haversineDistance(
//                    previousCoords[0], previousCoords[1],
//                    visit.getLatitude(), visit.getLongitude()
//            );
//        }
//        previousCoords = new Double[]{visit.getLatitude(), visit.getLongitude()};
//    }
//    return BigDecimal.valueOf(totalDistance);
//}
//
//private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
//    final int R = 6371; // Earth's radius in km
//    double dLat = Math.toRadians(lat2 - lat1);
//    double dLon = Math.toRadians(lon2 - lon1);
//    double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
//            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
//                    Math.sin(dLon / 2) * Math.sin(dLon / 2);
//    return R * (2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
//}