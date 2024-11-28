/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.FieldType;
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
@Table(name = "questions")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Questions extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_element_id")
    private Long parentElementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "parent_element_type")
    private ElementType parentElementType;

    @Column(name = "question_template_id")
    private Long questionsTemplateId;

    @Column(name = "active")
    private Boolean active;

    @Enumerated(EnumType.STRING)
    @Column(name = "field_type")
    private FieldType fieldType;

    @Column(name = "question")
    private String question;

    @Column(name = "required")
    private Boolean required;

    @Column(name = "service_provider_id")
    private Long serviceProviderId;

    @Column(name = "score")
    private Double score;

    @Column(name = "file_id")
    private Long fileId;

    @Column(name = "note")
    private Boolean note;

    @Column(name = "parent_question_id")
    private Long parentQuestionId;

}
