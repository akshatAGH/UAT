/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDTO extends BaseDTO {
    private String username;
    private String phoneNo;
    private String email;
    private String firstName;
    private String lastName;
    //    private String gender;
    //    private String password;
    //    private Instant createdAt;
    //    private Instant updatedAt;
    private String accessToken;
}
