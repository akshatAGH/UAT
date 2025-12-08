/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.auth;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SignUpDTO extends BaseDTO {
    public String phoneNo;
    public String email;
    public String firstName;
    public String lastName;
    public String password;
    public List<String> role;
    public List<Long> millId;
    private String profilePic;
}
