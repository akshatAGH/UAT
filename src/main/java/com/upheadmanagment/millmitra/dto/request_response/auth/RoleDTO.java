/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class RoleDTO extends BaseDTO {

    private String roleName;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> permissionId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<PermissionDTO> permissionDTOList;
}