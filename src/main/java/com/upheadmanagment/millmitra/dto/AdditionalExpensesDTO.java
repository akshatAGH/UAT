/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AdditionalExpensesDTO extends BaseDTO {

//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private Long stateId;  //TODO: changes for Region
//    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
//    private StateDTO state;  //TODO: changes for Region

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Please provide region id")
    private Long regionId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private RegionDTO region;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Please provide product id")
    private Long productId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBagMappingDTO product;

    @RequireField(message = "Please provide price per quintal")
    private BigDecimal pricePerQuintal;
    @RequireField(message = "Please provide price per bag")
    private BigDecimal pricePerBag;
    @RequireField(message = "Please provide percentage")
    private BigDecimal percentage;

}
