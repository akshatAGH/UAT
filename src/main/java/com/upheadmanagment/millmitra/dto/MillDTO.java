/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MillDTO extends  BaseDTO{

    private String millName;
    private String millNameHindi;
    private String millAddress;
    private String millAddressHindi;
    private String millCity;
    private String millCityHindi;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long millState;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO state;

}
