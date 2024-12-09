/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MerchantDTO extends BaseDTO {
    @RequireField(message = "Name is required")
    private String name;
    private String nameHindi;
    private String contactNumber;
    @RequireField(message = "Whatsapp number is required")
    private String whatsappNumber;
    @RequireField(message = "State is required")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;
}
