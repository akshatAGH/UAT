/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InventoryDTO;
import com.upheadmanagment.millmitra.dto.records.Category;
import com.upheadmanagment.millmitra.dto.records.InventoryProduct;
import com.upheadmanagment.millmitra.dto.records.InventoryProductSpec;
import com.upheadmanagment.millmitra.entity.Inventory;
import com.upheadmanagment.millmitra.repository.InventoryRepo;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    @Autowired
    private InventoryRepo inventoryRepo;

    @Autowired
    private ModelMapper modelMapper;

    public List<Category> getInventoryInformation() {
        List<Inventory> inventories = inventoryRepo.findAllByDeletedFalse();

        Map<String, Map<String, List<Inventory>>> groupedData = inventories.stream()
                .collect(Collectors.groupingBy(
                        Inventory::getCategory,
                        Collectors.groupingBy(Inventory::getName)
                ));

        return groupedData.entrySet().stream().map(categoryEntry -> {
            String categoryName = categoryEntry.getKey();
            Map<String, List<Inventory>> productsMap = categoryEntry.getValue();

            List<InventoryProduct> products = productsMap.entrySet().stream().map(productEntry -> {
                String productName = productEntry.getKey();
                List<Inventory> productInventories = productEntry.getValue();

                List<InventoryProductSpec> productSpecs = productInventories.stream()
                        .map(inventory -> new InventoryProductSpec(inventory.getProductSpecs(), inventory.getStockKeepingUnit(), inventory.getQuantityType(), inventory.getMake()))
                        .collect(Collectors.toList());

                return new InventoryProduct(productName, productSpecs);
            }).collect(Collectors.toList());

            return new Category(categoryName, products);
        }).collect(Collectors.toList());
    }

    public List<InventoryDTO> getAllInventory() {
        return inventoryRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromInventoryEntity)
                .collect(Collectors.toList());
    }

    public InventoryDTO createInventory(InventoryDTO inventoryDTO) {
        Inventory inventory = modelMapper.map(inventoryDTO, Inventory.class);
        Inventory newInventory = inventoryRepo.saveAndFlush(inventory);
        newInventory.setStockKeepingUnit(createSKUKey(newInventory));
        return mapFromInventoryEntity(inventoryRepo.save(newInventory));
    }

    public List<InventoryDTO> createBatchInventory(List<InventoryDTO> inventoryDTOList) {
        List<InventoryDTO> inventoryDtos = new ArrayList<>();
        inventoryDTOList.forEach(inventoryDTO -> {
            Inventory inventory = modelMapper.map(inventoryDTO, Inventory.class);
            Inventory newInventory = inventoryRepo.saveAndFlush(inventory);
            newInventory.setStockKeepingUnit(createSKUKey(newInventory));
            inventoryDtos.add(mapFromInventoryEntity(inventoryRepo.save(newInventory)));
        });
        return inventoryDtos;
    }

    public InventoryDTO updateInventory(InventoryDTO inventoryDTO) {
        Inventory inventory = inventoryRepo.findById(inventoryDTO.getId()).orElseThrow(
                () -> new RuntimeException("Inventory not found")
        );

        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getCategory(), inventory::setCategory);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getName(), inventory::setName);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getProductSpecs(), inventory::setProductSpecs);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getMake(), inventory::setMake);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getQuantityType(), inventory::setQuantityType);

        return mapFromInventoryEntity(inventoryRepo.save(inventory));
    }

    public InventoryDTO deleteInventory(Long id) {
        Inventory inventory = inventoryRepo.findByIdAndDeletedFalse(id).orElseThrow(
                () -> new RuntimeException("Inventory not found")
        );
        inventory.setDeleted(true);
        return mapFromInventoryEntity(inventoryRepo.save(inventory));
    }

    private String createSKUKey(Inventory inventory) {
        return inventory.getName() + inventory.getProductSpecs() + inventory.getId();
    }

    public InventoryDTO mapFromInventoryEntity(Inventory inventory) {
        return modelMapper.map(inventory, InventoryDTO.class);
    }
}
