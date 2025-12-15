/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.contactmanagement;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
@DynamicUpdate
@Audited
public class Segmentation extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String profilePic;
    private String groupName;
    private String groupNameHindi;
    private String description;
    private String descriptionHindi;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> ids;
    private boolean partyId;
    private boolean brokerId;
    private boolean customerId;
    private boolean transporterId;
    private boolean favorite;

    @Column(name = "purchase_supplier")
    private boolean purchaseSupplier;
    @Column(name = "sales_supplier")
    private boolean salesSupplier;
}
