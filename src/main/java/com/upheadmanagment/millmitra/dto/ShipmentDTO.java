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
public class ShipmentDTO extends BaseDTO{
    public String truckNumber;
    public String truckImage;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS",timezone = "Asia/Kolkata")
    public LocalDateTime arrivalDate;
    public String driverName;
    public String driverImage;
    private String invoiceNumber;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS",timezone = "Asia/Kolkata")
    private LocalDateTime invoiceDate;
    private String supplier;
    private BigDecimal weight;
    private String weightUnit;
    private Integer bags;
    private BigDecimal freightAmount;
    public Long transactionId;
    public String invoiceImage;
}
