/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.auth;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PermissionHierarchyDTO extends BaseDTO {
    private boolean isLeaf;
    private String accessKey;
    private Map<String, Object> leafNode;
}
