/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.purchase;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

/**
 * QualityCardViewDTO - DTO for QualityCardView entity.
 *
 * @author SUNIT MAL
 * @since 16-04-26
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QualityCardViewDTO extends BaseDTO {
    private String viewElement;
}

