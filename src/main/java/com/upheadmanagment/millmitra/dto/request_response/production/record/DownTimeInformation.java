/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production.record;

import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;

public record DownTimeInformation(
        String firstColumnInfo,
        TimeFormatDTO timeFormat,
        String Remark
) {
}
