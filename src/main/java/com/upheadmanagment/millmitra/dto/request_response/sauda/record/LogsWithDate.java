/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.record;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductQuantityLogDTO;

import java.util.List;

public record LogsWithDate(String date, List<ProductQuantityLogDTO> log) {
}
