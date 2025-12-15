/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.form;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ElementTemplateDTO extends BaseDTO {

    private String elementType;
    private String version;
    private String parentVersion;
    private String formName;
    private String formNameHindi;
    private boolean active;
    private List<QuestionsTemplateDTO> questionsTemplateDTOS;
}
