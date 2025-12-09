/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * BaseServiceImpl
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Service
@Slf4j
public class BrokerAppBaseService extends BaseService {
    @Autowired
    protected ModelMapper modelMapper;

    /**
     * mapFromEntityToDTO - Maps a Routes entity to a DTO.
     * <p>
     * Converts a Routes entity to a RoutesDTO.
     *
     * @param routes The Routes entity to map.
     * @return RoutesDTO containing the mapped details.
     */
    protected RoutesResponse mapToDTO(Routes routes) {
        if (routes == null) {
            return null;
        }
        return modelMapper.map(routes, RoutesResponse.class);
    }
}
