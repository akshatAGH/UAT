/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production;

import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDetailsDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShiftReportDTO {
    private String firstColumnInfo;
    private TimeFormatDTO timeFormat;
    private List<ProductDetailsDTO> productDetails;
}