/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.settings.dynamic_form;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.io.Serial;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "questions_answers")
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@DynamicUpdate
@DynamicInsert
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QuestionsAnswers extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "answer")
    private String answer;
    @Column(name = "answer_hindi")
    private String answerHindi;

    @Column(name = "question_id")
    private Long questionId;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "notes")
    private String notes;
    @Column(name = "notes_hindi")
    private String notesHindi;
}
