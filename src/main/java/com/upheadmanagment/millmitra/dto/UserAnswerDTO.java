/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAnswerDTO extends BaseDTO{
    private Long questionId;
    private Long templateId;
    private Long elementId;
    private Long answerMappingId;
    private String answer;
    private boolean isAction;
    private String accessKey;
    private boolean action;
    private List<Long> questionIDs;
}
