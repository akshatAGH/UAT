/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ShipmentRequestDTO extends BaseDTO {
    public String truckNumber;
    public String truckImage;
    public LocalDateTime arrivalDate;
    public String driverName;
    public String driverImage;
    private String invoiceNumber;
    private LocalDateTime invoiceDate;
    private String supplier;
    private BigDecimal weight;
    private String weightUnit;
    private Integer bags;
    private BigDecimal freightAmount;
    public Long transactionId;
    public String invoiceImage;

    private Long saudaId;
    private Long brokerId;
}
