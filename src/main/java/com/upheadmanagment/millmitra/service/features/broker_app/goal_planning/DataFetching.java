/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.service.setting.MillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * DataFetching
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataFetching extends BrokerAppBaseService {

    private final UserRepo userRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final MillService millService;

    public List<UserDTO> findAllSalesExecutive(
            String search, Integer page, Integer size
    ) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<User> userPage;

        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            userPage = userRepo.findAllBaseOnRole(
                    Roles.SALE_MANAGER,
                    search,
                    pageable
            );
        } else {
            userPage = userRepo.findAllBaseOnRole(
                    Roles.SALE_MANAGER,
                    search,
                    userAuthProvider.getUserDetails().getMills(),
                    pageable
            );
        }

        return userPage.getContent().stream().map(user -> {
            UserDTO userDTO = modelMapper.map(user, UserDTO.class);
            userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                    millService::mapFromMillEntity
            ).toList());
            userDTO.setRole(collectRoleBase(user));
            return userDTO;
        }).toList();
    }

    public List<ProductBagMappingDTO> getAllProducts(boolean internalProduct) {
        if (internalProduct)
            return productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(productBagMapping -> {
                ProductBagMappingDTO mapping = this.mapFromProductBagMapping(productBagMapping);
                mapping.setProduct(null);
                return mapping;
            }).toList();

        List<ProductBagMapping> products = productBagMappingRepo.findAllByDeletedFalse();
        return products.stream().map(productBagMapping -> {
            ProductBagMappingDTO mapping = this.mapFromProductBagMapping(productBagMapping);
            mapping.setProduct(null);
            return mapping;
        }).toList();
    }
}
