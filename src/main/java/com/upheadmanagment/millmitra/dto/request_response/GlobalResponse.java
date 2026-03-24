/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class GlobalResponse<T> {
    int status;
    T data;
    Object pagination;
    String message;

    public static <T> GlobalResponse<T> of(
            int status,
            T response,
            String message
    ) {
        return new GlobalResponse<>(status, response, Map.of(), message);
    }

    public static <T> GlobalResponse<T> of(
            int status,
            T response,
            Object pagination,
            String message
    ) {
        return new GlobalResponse<>(status, response, pagination, message);
    }

}
