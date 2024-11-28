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
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.lang.annotation.ElementType;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "user_answers")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserAnswers extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_id")
    private Long questionId;

    @Column(name = "template_id")
    private Long templateId;

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "questions_answers", referencedColumnName = "id")
    private List<QuestionsAnswers> questionsAnswers;

    @Column(name = "element_id")
    private Long elementId;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "element_type")
    private ElementType elementType;

    @Column(name = "answer")
    private String answer;

    @Column(name = "question")
    private String question;

    @Lob
    @Column(name = "notes")
    private String notes;

    @Column(name = "question_answer_id")
    private Long questionAnswerId;

    @Column(name = "active")
    private Boolean active;

}
