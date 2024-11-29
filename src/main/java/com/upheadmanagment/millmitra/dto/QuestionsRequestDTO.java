/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuestionsRequestDTO extends BaseDTO {
    private Long elementId;
    private String templateName;
    private String templateDescription;
    private String elementType;
    private Boolean active;
    private String questionsTemplateType;
    private Boolean mandatory;
    private String version;
    private String parentVersion;

    private List<QuestionDTO> questionAnswers;

}