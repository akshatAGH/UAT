/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.settings.dynamic_form;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import com.upheadmanagment.millmitra.enums.purchase.form.FieldType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.enums.purchase.form.OptionType;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import com.upheadmanagment.millmitra.serializer.ListSerializerString;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "questions")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Questions extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_element_id")
    private Long parentElementId;

    @Column(name = "question_template_id")
    private Long questionsTemplateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "field_type")
    private FieldType fieldType;

    @Column(name = "question")
    private String question;

    @Column(name = "question_hindi")
    private String questionHindi;

    @Column(name = "required")
    private Boolean required;

    @Column(name = "active")
    private Boolean active;

    @Enumerated(EnumType.STRING)
    private FormSuffix formSuffix;

    @Enumerated(EnumType.STRING)
    private OptionType valueType;

    private String dynamicContentKey;

    private boolean action;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> questionIDs;

    private boolean singleRow;
    private String placeHolder;
    private String placeHolderHindi;
    private String accessKey;
    private boolean edit;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ArithmeticOperation operation = ArithmeticOperation.NONE;

    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerString.class)
    @Builder.Default
    private List<String> accessKeys = List.of();
}
