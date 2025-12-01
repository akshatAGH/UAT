/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.global.RecordStatus;
import com.upheadmanagment.millmitra.security.audit.AssociatedMillsEntityListener;
import com.upheadmanagment.millmitra.serializer.BooleanSerializerToString;
import com.upheadmanagment.millmitra.serializer.ListSerializerString;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@MappedSuperclass
@Data
@EntityListeners({AuditingEntityListener.class, AssociatedMillsEntityListener.class})
@Audited
public abstract class BaseEntity implements Serializable {

    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(name = "record_status")
    private RecordStatus recordStatus = RecordStatus.ACTIVE;

    @CreatedBy
    @Column(name = "created_by")
    private Long createdBy;

    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerString.class)
    private List<Long> associatedMillIds;

    @LastModifiedBy
    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(columnDefinition = "text")
    @Convert(converter = BooleanSerializerToString.class)
    private boolean deleted;
}