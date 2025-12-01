/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record;

import java.math.BigDecimal;

/**
 * AverageValues
 *
 * @author SUNIT MAL
 * @since 14-07-25
 */
public record AverageValues(
        BigDecimal averageMoisture,
        BigDecimal averageGluten,
        BigDecimal averageRefraction,
        BigDecimal averageHectorLiter,
        BigDecimal averageSedimentationValue
) {
}
