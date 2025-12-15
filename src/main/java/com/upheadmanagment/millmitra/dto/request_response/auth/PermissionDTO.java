/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.entity.auth.Permission;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PermissionDTO extends BaseDTO {
    private String name;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long parentId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Permission parent;
    private boolean isLeaf;
    private String accessKey;
}
