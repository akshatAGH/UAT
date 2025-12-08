/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.settings.dynamic_form;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.form.QuestionsTemplateType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.io.Serial;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "questions_template")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QuestionsTemplate extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_name")
    private String templateName;
    @Column(name = "template_name_hindi")
    private String templateNameHindi;

    @Column(name = "element_template_id")
    private Long elementTemplateId;

    @Lob
    @Column(name = "template_description")
    private String templateDescription;
    @Lob
    @Column(name = "template_description_hindi")
    private String templateDescriptionHindi;

    @Column(name = "active")
    private Boolean active;

    @Enumerated(EnumType.STRING)
    @Column(name = "questions_template_type")
    private QuestionsTemplateType questionsTemplateType;

    @Column(name = "mandatory")
    private Boolean mandatory;
}
