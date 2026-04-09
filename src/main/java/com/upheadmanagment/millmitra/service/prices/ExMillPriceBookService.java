/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.dto.request_response.prices.ExMillPriceBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.ExMillPriceDetails;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.ExMillPriceFormat;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ExMillPriceBookService extends BaseService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @PersistenceContext
    private EntityManager entityManager;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private RealizationService realizationService;
    @Autowired
    private ProductHelper productHelper;
    @Autowired
    private SalesSaudaHelper salesSaudaHelper;

    /**
     * Method: save
     * Title: Save Ex-Mill Price Book
     * <p>
     * This method saves an Ex-Mill Price Book entry.
     * It validates the existence of the associated mill and product bag mapping.
     * If valid, it maps the DTO to an entity, calculates the unit price per bag,
     * and persists the entity in the database.
     * Finally, it returns the saved entity as a DTO.
     *
     * @param exMillPriceBookDTO The DTO containing Ex-Mill Price Book details.
     * @return The saved Ex-Mill Price Book as a DTO.
     * @throws InvalidArgumentException If the input arguments are invalid.
     * @throws AppException             If an application-level error occurs.
     * @throws EntityNotFoundException  If the associated mill or product bag mapping is not found.
     */
    @Transactional
    public ExMillPriceBookDTO save(ExMillPriceBookDTO exMillPriceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (!millRepo.existsById(exMillPriceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.mill.notFound.message", null));
        }
        if (!productBagMappingRepo.existsById(exMillPriceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
        }
        ExMillPrice exMillPrice = mapper.map(exMillPriceBookDTO, ExMillPrice.class);
        // Resolve bag weight and noPerUnit for unit conversions
        ProductBagMapping pbm = productBagMappingRepo.findById(exMillPriceBookDTO.getProductBagMappingId()).orElse(null);
        BigDecimal bw  = (pbm != null && pbm.getBagWeight()  != null) ? BigDecimal.valueOf(pbm.getBagWeight())  : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null)  ? pbm.getNoPerUnit() : BigDecimal.ONE;

        if (Objects.isNull(exMillPriceBookDTO.getUnitPricePerBag())) {
            // Only per-quintal provided → auto-calculate per-bag
            exMillPrice.setUnitPricePerBag(salesSaudaHelper.getPricePerBag(
                    Objects.requireNonNullElse(exMillPriceBookDTO.getUnitPricePerQuintal(), BigDecimal.ZERO), bw, npu));
        } else {
            exMillPrice.setUnitPricePerBag(exMillPriceBookDTO.getUnitPricePerBag());
            // Only per-bag provided → auto-calculate per-quintal
            if (Objects.isNull(exMillPriceBookDTO.getUnitPricePerQuintal())) {
                exMillPrice.setUnitPricePerQuintal(salesSaudaHelper.getPricePerQuintal(
                        exMillPriceBookDTO.getUnitPricePerBag(), bw, npu));
            }
        }
        exMillPrice = exMillPriceRepo.save(exMillPrice);

        // Sync realizations when ex-mill price changes
        realizationService.onExMillPriceChange(exMillPrice.getMillId());

        return mapFromExMillPriceEntity(exMillPrice);
    }

    /**
     * Method: update
     * Title: Update Ex-Mill Price Book
     * <p>
     * This method updates an existing Ex-Mill Price Book entry or creates a new one if it doesn't exist.
     * It validates the existence of the associated mill and product bag mapping.
     * If valid, it updates the entity fields, calculates the unit price per bag, and persists the entity in the database.
     * Finally, it returns the updated entity as a DTO.
     *
     * @param priceBookDTO The DTO containing Ex-Mill Price Book details to update.
     * @return The updated Ex-Mill Price Book as a DTO.
     * @throws InvalidArgumentException If the input arguments are invalid.
     * @throws AppException             If an application-level error occurs.
     * @throws EntityNotFoundException  If the associated mill or product bag mapping is not found.
     */
    @Transactional
    public ExMillPriceBookDTO update(ExMillPriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (Objects.nonNull(priceBookDTO.getMillId()) && !millRepo.existsById(priceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.mill.notFound.message", null));
        }
        if (Objects.nonNull(priceBookDTO.getProductBagMappingId()) && !productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
        }
        ExMillPrice existingExMillPrice;
        if (priceBookDTO.getId() != null) {
            existingExMillPrice = exMillPriceRepo.findByIdAndDeletedFalse((priceBookDTO.getId())).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null)));
        } else {
            existingExMillPrice = new ExMillPrice();
        }
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getMillId(), existingExMillPrice::setMillId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getProductBagMappingId(), existingExMillPrice::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getUnitPricePerQuintal(), existingExMillPrice::setUnitPricePerQuintal);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getExtraction(), existingExMillPrice::setExtraction);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getBargain(), existingExMillPrice::setBargain);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getFreight(), existingExMillPrice::setFreight);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getGst(), existingExMillPrice::setGst);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getWeightPerUnit(), existingExMillPrice::setWeightPerUnit);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getNoPerUnit(), existingExMillPrice::setNoPerUnit);

        // Resolve product bag mapping for unit conversions (use DTO id if provided, else existing)
        Long pbmId = Objects.requireNonNullElse(priceBookDTO.getProductBagMappingId(), existingExMillPrice.getProductBagMappingId());
        ProductBagMapping pbm = pbmId != null ? productBagMappingRepo.findById(pbmId).orElse(null) : null;
        BigDecimal bw  = (pbm != null && pbm.getBagWeight()  != null) ? BigDecimal.valueOf(pbm.getBagWeight())  : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null)  ? pbm.getNoPerUnit() : BigDecimal.ONE;

        if (Objects.isNull(priceBookDTO.getUnitPricePerBag())) {
            // Only per-quintal provided → auto-calculate per-bag
            existingExMillPrice.setUnitPricePerBag(salesSaudaHelper.getPricePerBag(
                    Objects.requireNonNullElse(existingExMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO), bw, npu));
        } else {
            existingExMillPrice.setUnitPricePerBag(priceBookDTO.getUnitPricePerBag());
            // Only per-bag provided and per-quintal is absent → auto-calculate per-quintal
            if (Objects.isNull(priceBookDTO.getUnitPricePerQuintal())
                    && (existingExMillPrice.getUnitPricePerQuintal() == null
                        || existingExMillPrice.getUnitPricePerQuintal().compareTo(BigDecimal.ZERO) == 0)) {
                existingExMillPrice.setUnitPricePerQuintal(salesSaudaHelper.getPricePerQuintal(
                        priceBookDTO.getUnitPricePerBag(), bw, npu));
            }
        }

        existingExMillPrice = exMillPriceRepo.save(existingExMillPrice);

        // Sync realizations when ex-mill price changes
        realizationService.onExMillPriceChange(existingExMillPrice.getMillId());

        return mapFromExMillPriceEntity(existingExMillPrice);
    }

    /**
     * Method: batchUpdate
     * Title: Batch Update Ex-Mill Price Books
     * <p>
     * This method processes a batch of Ex-Mill Price Book updates.
     * It iterates through the provided list of DTOs, validates the existence of associated mills and product bag mappings,
     * and updates each valid entry using the `update` method. Invalid entries are skipped.
     * After processing, it sends a notification about the updates.
     *
     * @param priceBookRequest The list of Ex-Mill Price Book DTOs to update.
     * @return A list of successfully updated Ex-Mill Price Book DTOs.
     */
    @Transactional
    public List<ExMillPriceBookDTO> batchUpdate(List<ExMillPriceBookDTO> priceBookRequest) {
        List<ExMillPriceBookDTO> updatedPriceBooks = new ArrayList<>();

        for (ExMillPriceBookDTO priceBookDTO : priceBookRequest) {
            if (!millRepo.existsById(priceBookDTO.getMillId())) {
                continue;
            }
            if (!productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
                continue;
            }
            try {
                ExMillPriceBookDTO updatedPriceBook = update(priceBookDTO);
                updatedPriceBooks.add(updatedPriceBook);
            } catch (Exception ignored) {
            }
        }
        sendEditNotification(priceBookRequest);
        return updatedPriceBooks;
    }

    /**
     * Method: getAll
     * Title: Retrieve All Ex-Mill Price Books
     * <p>
     * This method fetches all Ex-Mill Price Book entries that are not marked as deleted.
     * It retrieves the data from the repository, maps the entities to DTOs, and returns the list of DTOs.
     *
     * @return A list of Ex-Mill Price Book DTOs.
     */
    public List<ExMillPriceBookDTO> getAll() {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        return exMillPrices.stream().map(this::mapFromExMillPriceEntity).toList();
    }

    /**
     * Method: delete
     * Title: Delete Ex-Mill Price Book
     * <p>
     * This method marks an Ex-Mill Price Book entry as deleted.
     * It retrieves the entity by its ID, sets its `deleted` flag to true,
     * and saves the updated entity back to the database.
     * Finally, it returns the updated entity as a DTO.
     *
     * @param id The ID of the Ex-Mill Price Book to delete.
     * @return The deleted Ex-Mill Price Book as a DTO.
     * @throws InvalidArgumentException If the input arguments are invalid.
     * @throws AppException             If an application-level error occurs.
     * @throws EntityNotFoundException  If the Ex-Mill Price Book is not found.
     */
    @Transactional
    public ExMillPriceBookDTO delete(Long id) throws InvalidArgumentException, AppException, EntityNotFoundException {
        ExMillPrice exMillPrice = exMillPriceRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null)));
        exMillPrice.setDeleted(true);
        exMillPrice = exMillPriceRepo.save(exMillPrice);

        // Sync realizations when ex-mill price is deleted
        realizationService.onExMillPriceChange(exMillPrice.getMillId());

        return mapFromExMillPriceEntity(exMillPrice);
    }

    /**
     * Method: getExMillPriceFormat
     * Title: Retrieve Ex-Mill Price Format
     * <p>
     * This method retrieves the Ex-Mill Price Format for all mills and their associated product bag mappings.
     * It fetches the required data from the repository, filters it based on user roles, and maps it into a structured format.
     * The method returns the formatted data along with the last update timestamp.
     *
     * @return A response containing the Ex-Mill Price Format and the last update timestamp.
     */
    public ResponseWithLastUpdate<ExMillPriceFormat> getExMillPriceFormat(String name) {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();

        List<Mill> mills;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills());
        }

        if (StringUtils.hasText(name)) {
            String search = name.toLowerCase();
            productBagMappings = productBagMappings.stream()
                    .filter(p -> (p.getProduct().getProductName() != null && p.getProduct().getProductName().toLowerCase().contains(search)) ||
                            (p.getProduct().getProductNameHindi() != null && p.getProduct().getProductNameHindi().toLowerCase().contains(search)))
                    .toList();
        }

        final List<ProductBagMapping> filteredMappings = productBagMappings;
        List<ExMillPriceFormat> priceFormats = mills.stream().map(mill -> {
            List<ExMillPriceDetails> details = filteredMappings.stream().map(product -> {
                ExMillPrice exMillPrice = exMillPrices.stream()
                        .filter(p -> p.getMillId().equals(mill.getId()) &&
                                p.getProductBagMappingId().equals(product.getId()))
                        .findFirst()
                        .orElse(null);

                return new ExMillPriceDetails(
                        mill.getId(),
                        exMillPrice != null ? exMillPrice.getId() : null,
                        product.getId(),
                        productHelper.buildSkuLanguageAwareSpaced(product),
                        productHelper.buildSkuHindiRaw(product),
                        exMillPrice != null ? exMillPrice.getUnitPricePerQuintal() : null,
                        exMillPrice != null ? exMillPrice.getUnitPricePerBag() : null,
                        exMillPrice != null ? exMillPrice.getExtraction() : null,
                        exMillPrice != null ? exMillPrice.getBargain() : null,
                        exMillPrice != null ? exMillPrice.getFreight() : null,
                        exMillPrice != null ? exMillPrice.getGst() : null,
                        exMillPrice != null ? exMillPrice.getWeightPerUnit() : null,
                        exMillPrice != null ? exMillPrice.getNoPerUnit() : null
                );
            }).collect(Collectors.toList());

            return new ExMillPriceFormat(
                    mill.getId(),
                    LanguageDetect.getFieldValue(mill, "millName"),
                    mill.getMillNameHindi(),
                    details
            );
        }).collect(Collectors.toList());

        return new ResponseWithLastUpdate<>(priceFormats, exMillPriceRepo.findLastUpdateTime());
    }

    /**
     * Method: revertToPreviousVersion
     * Title: Revert to Previous Version
     * <p>
     * This method reverts an Ex-Mill Price Book entry to its previous version.
     * It uses Hibernate Envers to fetch the revision history of the entity.
     * If a previous revision exists, it retrieves the entity's state from that revision,
     * saves it back to the database, and returns the reverted entity as a DTO.
     * If no previous revision is found, an exception is thrown.
     *
     * @param id The ID of the Ex-Mill Price Book to revert.
     * @return The reverted Ex-Mill Price Book as a DTO.
     * @throws AppException If no previous revision exists or an error occurs during the process.
     */
    @Transactional
    public ExMillPriceBookDTO revertToPreviousVersion(Long id) throws AppException {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(ExMillPrice.class, id);
        if (revisions.isEmpty() || revisions.size() < 2) {
            throw new AppException(massagesUtil.languageProcess("global.revision.notFound", null));
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        ExMillPrice previousVersion = auditReader.find(ExMillPrice.class, id, previousRevision);

        if (previousVersion != null) {
            previousVersion = exMillPriceRepo.save(previousVersion);
            return mapper.map(previousVersion, ExMillPriceBookDTO.class);
        } else {
            throw new AppException(massagesUtil.languageProcess("global.revision.error", null));
        }
    }

    public List<ExMillPriceBookDTO> generateExMillPrice(Long millId) {

        // Validate millId
        if (millId == null || !millRepo.existsById(millId)) {
            return Collections.emptyList();
        }

        // Fetch all product bag mappings which have calculation fields set
        List<ProductBagMapping> mappings = productBagMappingRepo.findAllByDeletedFalse();
        List<ProductBagMapping> calculableMappings = mappings.stream()
                .filter(p -> p.getParentProductBagMapping() != null)
                .filter(p -> p.getOperation() != null && p.getOperation() != ArithmeticOperation.NONE)
                .filter(p -> p.getOperationValue() != null)
                .toList();

        List<ExMillPriceBookDTO> result = new ArrayList<>();
        Set<Long> processed = new HashSet<>();

        // Iteratively compute while progress is possible to handle multi-level dependencies
        boolean progress;
        int guard = 0;
        do {
            progress = false;
            guard++;
            for (ProductBagMapping child : calculableMappings) {
                if (processed.contains(child.getId())) {
                    continue;
                }
                ProductBagMapping parent = child.getParentProductBagMapping();
                if (parent == null) {
                    continue;
                }
                // Find parent ExMillPrice for the given mill (must be present or computed in previous iterations)
                Optional<ExMillPrice> parentPriceOpt = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(parent.getId(), millId);
                if (parentPriceOpt.isEmpty()) {
                    // Parent not available yet; will be retried in next iteration if it becomes available
                    continue;
                }

                ExMillPrice parentPrice = parentPriceOpt.get();
                // If parent price (per quintal) is null, skip updating this child for now
                if (parentPrice.getUnitPricePerQuintal() == null) {
                    continue;
                }
                BigDecimal parentQuintal = parentPrice.getUnitPricePerQuintal();
                BigDecimal opValue = child.getOperationValue();
                ArithmeticOperation op = child.getOperation();

                // Apply operation on unitPricePerQuintal
                BigDecimal childQuintal;
                switch (op) {
                    case ADDITION -> childQuintal = parentQuintal.add(opValue);
                    case SUBTRACTION -> childQuintal = parentQuintal.subtract(opValue);
                    case MULTIPLICATION -> childQuintal = parentQuintal.multiply(opValue);
                    case DIVISION -> {
                        if (opValue.compareTo(BigDecimal.ZERO) == 0) {
                            // Avoid division by zero; skip
                            continue;
                        }
                        childQuintal = parentQuintal.divide(opValue, 3, RoundingMode.HALF_UP);
                    }
                    case NONE -> {
                        // No calculation; skip
                        continue;
                    }
                    default -> {
                        // Unknown operation; skip
                        continue;
                    }
                }

                // Compute per bag price using child bag weight & noPerUnit via SalesSaudaHelper
                BigDecimal childBw  = child.getBagWeight()  != null ? BigDecimal.valueOf(child.getBagWeight())  : BigDecimal.ONE;
                BigDecimal childNpu = child.getNoPerUnit() != null ? child.getNoPerUnit() : BigDecimal.ONE;
                BigDecimal childPerBag = salesSaudaHelper.getPricePerBag(childQuintal, childBw, childNpu);

                // Upsert child ExMillPrice
                Optional<ExMillPrice> existingChildOpt = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(child.getId(), millId);
                ExMillPrice childPrice = existingChildOpt.orElseGet(ExMillPrice::new);
                childPrice.setMillId(millId);
                childPrice.setProductBagMappingId(child.getId());
                childPrice.setUnitPricePerQuintal(childQuintal);
                childPrice.setUnitPricePerBag(childPerBag);

                ExMillPrice saved = exMillPriceRepo.save(childPrice);
                result.add(mapFromExMillPriceEntity(saved));
                processed.add(child.getId());
                progress = true;
            }
            // Guard against infinite loops in case of cycles; we break after size+2 iterations
        } while (progress && guard <= calculableMappings.size() + 2);

        return result;
    }

    /**
     * Method: sendEditNotification
     * Title: Send Edit Notification
     * <p>
     * This method sends a notification to inform users about updates to Ex-Mill prices.
     * It collects the IDs of mills from the provided price book request, retrieves their names,
     * and sends a notification using the Firebase service.
     */
    @Async
    protected void sendEditNotification(List<ExMillPriceBookDTO> priceBookRequest) {
        Set<Long> millIds = priceBookRequest.stream()
                .map(ExMillPriceBookDTO::getMillId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> millNames = millRepo.findAllById(millIds).stream()
                .map(Mill::getMillName)
                .toList();
        firebaseService.sendNotification(
                "Ex-Mill prices updated",
                String.format("Ex-mill prices have been updated for %s ",
                        StringUtils.hasLength(String.join(", ", millNames)) ? String.join(", ", millNames) : "--"),
                "dashboard",
                Roles.SALE_MANAGER,
                Map.of(
                        "index", "0"
                )

        );
    }
}
