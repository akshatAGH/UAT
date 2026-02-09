/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDTO extends BaseDTO {
    private String profilePic;
    private String username;
    private String phoneNo;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> role;
    private List<String> broker_role = new ArrayList<>();
    private List<MillDTO> mill;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String accessToken;
}
