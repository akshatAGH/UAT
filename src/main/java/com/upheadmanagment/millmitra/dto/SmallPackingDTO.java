/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SmallPackingDTO extends BaseDTO {

    private ProductBagMappingDTO products;
    private Long productId;

    private Long totalSmallPackingId;

    private BigDecimal opening;
    private BigDecimal production;
    private BigDecimal delivery;
    private BigDecimal closing;
}
