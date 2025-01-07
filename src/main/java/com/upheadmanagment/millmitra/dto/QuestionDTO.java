/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.enums.FieldType;
import com.upheadmanagment.millmitra.enums.FormSuffix;
import com.upheadmanagment.millmitra.enums.OptionType;
import com.upheadmanagment.millmitra.serializer.ListToJsonConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuestionDTO extends BaseDTO {
    private Long parentElementId;
    private Long questionsTemplateId;
    private String fieldType;
    private String question;
    private Boolean required;
    private String formSuffix;
    private String optionType;
    private Boolean active;
    private boolean singleRow;
    private String placeHolder;
    private List<QuestionsAnswersDTO> questionsAnswersDTOS;
    private String userAnswer;
    private boolean action;
    private List<Long> questionIDs;
    private String accessKey;
    private boolean edit;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String dynamicContentKey;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String dynamicContentValue;
}


