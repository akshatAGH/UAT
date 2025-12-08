/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.form;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FormDeleteDTO extends BaseDTO {
    private boolean isElementDelete;
    private boolean isTemplateDelete;
    private boolean isQuestionDelete;
    private boolean isOptionDelete;
    private List<Long> queryIds;
}
