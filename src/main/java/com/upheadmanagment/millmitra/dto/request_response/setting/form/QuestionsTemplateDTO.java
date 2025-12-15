/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.form;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class QuestionsTemplateDTO extends BaseDTO {

    private String templateName;
    private String templateNameHindi;
    private Long ElementTemplateId;
    private String templateDescription;
    private String templateDescriptionHindi;
    private Boolean active;
    private String questionsTemplateType;
    private Boolean mandatory;

    private List<QuestionDTO> questions;

}