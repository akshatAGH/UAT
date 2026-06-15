/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.route;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

/**
 * RoutesDTO Data Transfer Object for Routes entity.
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutesResponse extends BaseDTO {
    private Long millId;
    private String routeName;
    private String areaCovered;
    private Double latitude;
    private Double longitude;
    private double radiusInKm;
}

