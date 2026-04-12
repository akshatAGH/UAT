/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventorySupplierDTO;
import com.upheadmanagment.millmitra.entity.inventory.InventorySupplier;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.InventorySupplierRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InventorySupplierService extends BaseService {

    @Autowired
    private InventorySupplierRepo inventorySupplierRepo;

    @Autowired
    private ModelMapper modelMapper;

    /**
     * Creates a new inventory supplier.
     *
     * @param dto the supplier data
     * @return the created supplier DTO
     * @throws AppException if GST or PAN number already exists
     */
    @Transactional
    public InventorySupplierDTO createSupplier(InventorySupplierDTO dto) throws AppException {
        log.info("Creating inventory supplier: {}", dto.getName());

        if (StringUtils.hasText(dto.getGstNo()) && inventorySupplierRepo.existsByGstNoAndDeletedFalse(dto.getGstNo())) {
            throw new AppException("Supplier with GST No '" + dto.getGstNo() + "' already exists.");
        }
        if (StringUtils.hasText(dto.getPanNo()) && inventorySupplierRepo.existsByPanNoAndDeletedFalse(dto.getPanNo())) {
            throw new AppException("Supplier with PAN No '" + dto.getPanNo() + "' already exists.");
        }

        InventorySupplier entity = modelMapper.map(dto, InventorySupplier.class);
        entity.setId(null);

        InventorySupplier saved = inventorySupplierRepo.save(entity);
        log.info("Inventory supplier created with id: {}", saved.getId());
        return modelMapper.map(saved, InventorySupplierDTO.class);
    }

    /**
     * Returns all active suppliers, optionally filtered by search keyword and paginated.
     *
     * @param page   page number (0-based); ignored when size is 0
     * @param size   page size; 0 means return all records
     * @param search optional search keyword (name, contact, GST, PAN)
     * @return list or paginated container of supplier DTOs
     */
    public Object getAllSuppliers(int page, int size, String search) {
        log.info("Fetching inventory suppliers - page: {}, size: {}, search: {}", page, size, search);

        if (size > 0) {
            Pageable pageable = PageRequest.of(page, size);
            Page<InventorySupplier> pageResult = StringUtils.hasText(search)
                    ? inventorySupplierRepo.searchAllByDeletedFalse(search, pageable)
                    : inventorySupplierRepo.findAllByDeletedFalse(pageable);

            List<InventorySupplierDTO> content = pageResult.getContent().stream()
                    .map(s -> modelMapper.map(s, InventorySupplierDTO.class))
                    .collect(Collectors.toList());

            Pagination pagination = new Pagination(
                    pageResult.getNumber(),
                    pageResult.getTotalElements(),
                    pageResult.getTotalPages()
            );
            return new ContainWithPageInformation(content, pagination);
        }

        List<InventorySupplier> suppliers = StringUtils.hasText(search)
                ? inventorySupplierRepo.searchAllByDeletedFalse(search)
                : inventorySupplierRepo.findAllByDeletedFalse();

        return suppliers.stream()
                .map(s -> modelMapper.map(s, InventorySupplierDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * Returns a single supplier by ID.
     *
     * @param id supplier ID
     * @return supplier DTO
     * @throws EntityNotFoundException if not found
     */
    public InventorySupplierDTO getSupplierById(Long id) throws EntityNotFoundException {
        log.info("Fetching inventory supplier with id: {}", id);
        InventorySupplier entity = inventorySupplierRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("Inventory supplier not found with id: " + id));
        return modelMapper.map(entity, InventorySupplierDTO.class);
    }

    /**
     * Updates an existing supplier.
     *
     * @param dto supplier DTO with updated fields (id required)
     * @return updated supplier DTO
     * @throws EntityNotFoundException if supplier not found
     * @throws AppException            if GST or PAN conflicts with another record
     */
    @Transactional
    public InventorySupplierDTO updateSupplier(InventorySupplierDTO dto) throws EntityNotFoundException, AppException {
        log.info("Updating inventory supplier with id: {}", dto.getId());

        InventorySupplier entity = inventorySupplierRepo.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException("Inventory supplier not found with id: " + dto.getId()));

        if (StringUtils.hasText(dto.getGstNo()) &&
                inventorySupplierRepo.existsByGstNoAndIdNotAndDeletedFalse(dto.getGstNo(), dto.getId())) {
            throw new AppException("Supplier with GST No '" + dto.getGstNo() + "' already exists.");
        }
        if (StringUtils.hasText(dto.getPanNo()) &&
                inventorySupplierRepo.existsByPanNoAndIdNotAndDeletedFalse(dto.getPanNo(), dto.getId())) {
            throw new AppException("Supplier with PAN No '" + dto.getPanNo() + "' already exists.");
        }

        PartialUpdateUtil.updateIfNotNull(dto.getName(), entity::setName);
        PartialUpdateUtil.updateIfNotNull(dto.getContactNumber(), entity::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(dto.getAddress(), entity::setAddress);
        PartialUpdateUtil.updateIfNotNull(dto.getState(), entity::setState);
        PartialUpdateUtil.updateIfNotNull(dto.getStateCode(), entity::setStateCode);
        PartialUpdateUtil.updateIfNotNull(dto.getGstNo(), entity::setGstNo);
        PartialUpdateUtil.updateIfNotNull(dto.getPanNo(), entity::setPanNo);

        InventorySupplier saved = inventorySupplierRepo.save(entity);
        log.info("Inventory supplier updated with id: {}", saved.getId());
        return modelMapper.map(saved, InventorySupplierDTO.class);
    }

    /**
     * Soft-deletes a supplier by ID.
     *
     * @param id supplier ID
     * @throws EntityNotFoundException if supplier not found
     */
    @Transactional
    public void deleteSupplier(Long id) throws EntityNotFoundException {
        log.info("Soft-deleting inventory supplier with id: {}", id);
        InventorySupplier entity = inventorySupplierRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("Inventory supplier not found with id: " + id));
        entity.setDeleted(true);
        inventorySupplierRepo.save(entity);
        log.info("Inventory supplier soft-deleted with id: {}", id);
    }
}


