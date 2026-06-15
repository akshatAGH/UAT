/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.dispatch;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.DispatchType;
import com.upheadmanagment.millmitra.serializer.PodImageUrlsSerializer;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class DispatchDelivery extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long productSaudaResponseId;
    /**
     * Linked delivery challan id (if any). Stored to keep an explicit reference
     * between dispatch and challan for later lookup/reporting.
     */
    private Long challanId;
    private String senderName;
    @Enumerated(EnumType.STRING)
    private DispatchType dispatchType;
    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    private Long brokerId;

    private Long customerId;

    private BigDecimal loadingCharges;

    @Enumerated(EnumType.STRING)
    private DispatchStatus status;

    private BigDecimal billWeight;
    private BigDecimal kathaWeight;
    private String biltyNo;
    private boolean invoice;

    /**
     * User-editable Tally voucher number sent in sales voucher preview.
     */
    private String tallyVoucherNumber;

    /**
     * POD (Proof of Delivery) image URLs - uploaded after delivery to broker/party
     */
    @Convert(converter = PodImageUrlsSerializer.class)
    @Column(name = "pod_image_url", columnDefinition = "LONGTEXT")
    private List<String> podImageUrls;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
