/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.helper;

import java.util.Map;

/**
 * Holds the split data/pagination result for the broker-customer paged response.
 * {@code data} contains the actual lists keyed by "customer" and "broker".
 * {@code pagination} contains separate {@link Pagination} info for each.
 */
public record BrokerCustomerPagedResponse(
        Map<String, Object> data,
        Map<String, Pagination> pagination
) {
}

