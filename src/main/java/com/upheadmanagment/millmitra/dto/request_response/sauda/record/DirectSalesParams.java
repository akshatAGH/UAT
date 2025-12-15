/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.record;


import com.upheadmanagment.millmitra.dto.request_response.prices.record.AdditionalExpensivenessRecord;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.FreightRecord;

import java.util.List;

public record DirectSalesParams(
    List<FreightRecord> freightRecords,
    List<AdditionalExpensivenessRecord> additionalExpensivenessRecordRecords
) {
}
