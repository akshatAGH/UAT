/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory.record;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public record GroupedInventoryLogRecord(
        @JsonProperty("date") String date,
        @JsonProperty("logs") List<Log> logs
) {

    public record Log(
            @JsonProperty("groupId") String groupId,
            @JsonProperty("inventory") Inventory inventory,
            @JsonProperty("quantity") BigDecimal quantity
    ) {}

    public record Inventory(
            @JsonProperty("name") String name,
            @JsonProperty("stockKeepingUnit") String stockKeepingUnit
    ) {}
}
