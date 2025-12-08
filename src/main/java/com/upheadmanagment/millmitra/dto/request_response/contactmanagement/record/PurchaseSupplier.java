/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record;

import java.util.List;

public record PurchaseSupplier(
        List<Long> brokerIds,
        List<Long> PartyIds,
        List<Long> segmentIds
) {
}
