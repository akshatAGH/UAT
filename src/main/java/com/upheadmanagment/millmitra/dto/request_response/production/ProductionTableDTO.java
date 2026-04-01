/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production;

import com.upheadmanagment.millmitra.dto.request_response.production.record.DownTimeInformation;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductionTableDTO {
    private String shiftId;
    private Long referenceId;
    private List<HeaderInformation> headerInformation;
    private List<ShiftReportDTO> bodyInformation;
    private List<FooterInformation> footerInformation;
    private List<FooterInformation> adjustmentInformation;
    private Object adjustmentRequest;
    private Object smallPacking;
    private Object shootingReport;
    private ReprocessingDTO reprocessing;
    private List<DownTimeInformation> downTimeInformation;
    private List<ElementTemplateDTO> qualityCheckInformation;
}
