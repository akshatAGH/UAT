/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.lang.annotation.ElementType;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "element_questions_template_mapping")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ElementQuestionsTemplateMapping extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "element_id")
    private Long elementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "element_type")
    private ElementType elementType;

    @Column(name = "questions_template_id")
    private Long questionsTemplateId;

    @Column(name = "version")
    private Integer version;

    @Column(name = "human_readable_version")
    private String humanReadableVersion;

    @Column(name = "parent_version")
    private Integer parentVersion;

}
