/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity.dispatch;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@DynamicUpdate
@Audited
public class DeliveryLog extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long dispatchDeliveryId;

    private String transporterName;
    private String truckName;
    private String inTime;
    private String outTime;

}
