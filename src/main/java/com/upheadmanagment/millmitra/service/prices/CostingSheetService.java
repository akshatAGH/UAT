/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.CostingSheetDTO;
import com.upheadmanagment.millmitra.entity.prices.CostingSheet;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.prices.CostingSheetRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CostingSheetService extends BaseService {

    @Autowired
    private CostingSheetRepo costingSheetRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    public List<CostingSheetDTO> getAll() {
        return costingSheetRepo.findAllByDeletedFalse().stream().map(this::mapFromEntity).toList();
    }

    public List<CostingSheetDTO> getByProduct(Long productBagMappingId) {
        return costingSheetRepo.findAllByProductBagMappingIdAndDeletedFalse(productBagMappingId).stream().map(this::mapFromEntity).toList();
    }

    public CostingSheetDTO getById(Long id) throws EntityNotFoundException {
        return costingSheetRepo.findByIdAndDeletedFalse(id).map(this::mapFromEntity).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
    }

    @Transactional
    public CostingSheetDTO create(CostingSheetDTO dto) throws EntityNotFoundException {
        ProductBagMapping pbm = productBagMappingRepo.findByIdAndDeletedFalse(dto.getProductBagMappingId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        CostingSheet entity = modelMapper.map(dto, CostingSheet.class);
        entity.setProductBagMappingId(pbm.getId());
        return mapFromEntity(costingSheetRepo.save(entity));
    }

    @Transactional
    public CostingSheetDTO update(CostingSheetDTO dto) throws EntityNotFoundException {
        CostingSheet entity = costingSheetRepo.findByIdAndDeletedFalse(dto.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(dto.getProductBagMappingId(), entity::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(dto.getExtraction(), entity::setExtraction);
        PartialUpdateUtil.updateIfNotNull(dto.getBargain(), entity::setBargain);
        PartialUpdateUtil.updateIfNotNull(dto.getFreight(), entity::setFreight);
        PartialUpdateUtil.updateIfNotNull(dto.getGst(), entity::setGst);
        PartialUpdateUtil.updateIfNotNull(dto.getWeightPerUnit(), entity::setWeightPerUnit);
        PartialUpdateUtil.updateIfNotNull(dto.getNoPerUnit(), entity::setNoPerUnit);
        return mapFromEntity(costingSheetRepo.save(entity));
    }

    @Transactional
    public CostingSheetDTO delete(Long id) throws EntityNotFoundException {
        CostingSheet entity = costingSheetRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        return mapFromEntity(costingSheetRepo.save(entity));
    }

    private CostingSheetDTO mapFromEntity(CostingSheet entity) {
        CostingSheetDTO dto = modelMapper.map(entity, CostingSheetDTO.class);
        if (entity.getProductBagMappingId() != null) {
            productBagMappingRepo.findById(entity.getProductBagMappingId()).ifPresent(p -> dto.setProduct(this.mapFromProductBagMapping(p)));
        }
        dto.setProductBagMappingId(entity.getProductBagMappingId());
        return dto;
    }
}

