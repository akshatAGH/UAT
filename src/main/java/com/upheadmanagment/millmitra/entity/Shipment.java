/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "shipment")
@DynamicUpdate
@Audited
public class Shipment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //truck details
    private String truckNumber;
    private String truckImage;
    private LocalDateTime arrivalDate;
    //driver details
    private String driverName;
    private String driverImage;
    //invoice details
    private String invoiceNumber;
    private LocalDateTime invoiceDate;
    private String invoiceImage;
    //supplier details
    private String supplier;
    //weight details
    private BigDecimal weight;
    private String weightUnit;
    //Bags details
    private Integer bags;

    private BigDecimal freightAmount;
    private Long saudaId;
    private Long brokerId;
    private Long partyId;

//    private Long mill; // TODO: Require to add mill details
}