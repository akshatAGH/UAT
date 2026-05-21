/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.inward.GatePassDTO;
import com.upheadmanagment.millmitra.entity.inward.GatePass;
import com.upheadmanagment.millmitra.entity.sync.WeightSync;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inward.GatePassRepo;
import com.upheadmanagment.millmitra.repository.sync.WeightSyncRepo;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class GatePassService {

    @Autowired
    private GatePassRepo gatePassRepo;

    @Autowired
    private PartyRepo partyRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;

    @Autowired
    private UserAuthProvider userAuthProvider;

    @Autowired
    private WeightSyncRepo weightSyncRepo;

    /**
     * Creates a new gate pass.
     *
     * @param requestDTO The GatePassDTO containing gate pass details.
     * @return GatePassDTO containing the saved gate pass details.
     * @throws AppException If an error occurs while saving the gate pass.
     */
    @Transactional
    public GatePassDTO createGatePass(GatePassDTO requestDTO) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        try {
            GatePass gatePass = modelMapper.map(requestDTO, GatePass.class);

            // Auto-generate gate pass number if not provided
            if (!StringUtils.hasLength(gatePass.getGatePassNumber())) {
                gatePass.setGatePassNumber(generateGatePassNumber());
            }

            // Set supplierId from Party repository if supplier name is provided
            if (StringUtils.hasLength(gatePass.getSupplier())) {
                GatePass finalGatePass = gatePass;
                partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(gatePass.getSupplier()).ifPresent(
                        party -> finalGatePass.setSupplierId(party.getId())
                );
            }

            // Set arrival date if not provided
            if (Objects.isNull(gatePass.getArrivalDate())) {
                gatePass.setArrivalDate(LocalDateTime.now());
            }

            if (Objects.isNull(gatePass.getInTime())) {
                gatePass.setInTime(gatePass.getArrivalDate());
            }

            if (Objects.isNull(gatePass.getActualTime())) {
                gatePass.setActualTime(LocalDateTime.now());
            }

            // Set default truck image if not provided
            if (!StringUtils.hasLength(gatePass.getTruckImage())) {
                gatePass.setTruckImage(baseUrl + "/media/truck.png");
            }

            gatePass.setAssignedToSauda(Boolean.TRUE.equals(requestDTO.getAssignedToSauda()));

            gatePass = gatePassRepo.save(gatePass);
            log.info("Gate pass created successfully with ID: {}", gatePass.getId());
            return mapToDTO(gatePass);
        } catch (Exception e) {
            log.error("Error while saving gate pass", e);
            throw new AppException(massagesUtil.languageProcess("GatePassService.createGatePass.AppException.message", null));
        }
    }

    /**
     * Updates an existing gate pass.
     *
     * @param id         The ID of the gate pass to update.
     * @param requestDTO The GatePassDTO containing updated gate pass details.
     * @return GatePassDTO containing the updated gate pass details.
     * @throws EntityNotFoundException If the gate pass with the given ID is not found.
     * @throws AppException            If an error occurs while updating the gate pass.
     */
    @Transactional
    public GatePassDTO updateGatePass(Long id, GatePassDTO requestDTO) throws EntityNotFoundException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();

        GatePass existingGatePass = findAccessibleGatePassById(id);

        try {
            // Update fields if provided
            updateGatePassFields(existingGatePass, requestDTO);

            // Set supplierId from Party repository if supplier name is provided
            if (StringUtils.hasLength(existingGatePass.getSupplier())) {
                GatePass finalGatePass = existingGatePass;
                partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(existingGatePass.getSupplier()).ifPresent(
                        party -> finalGatePass.setSupplierId(party.getId())
                );
            }

            // Set default truck image if empty
            if (!StringUtils.hasLength(existingGatePass.getTruckImage())) {
                existingGatePass.setTruckImage(baseUrl + "/media/truck.png");
            }

            existingGatePass = gatePassRepo.save(existingGatePass);
            log.info("Gate pass updated successfully with ID: {}", existingGatePass.getId());
            return mapToDTO(existingGatePass);
        } catch (Exception e) {
            log.error("Error while updating gate pass", e);
            throw new AppException(massagesUtil.languageProcess("GatePassService.updateGatePass.AppException.message", null));
        }
    }

    /**
     * Retrieves a gate pass by its ID.
     *
     * @param id The ID of the gate pass to retrieve.
     * @return GatePassDTO containing the gate pass details.
     * @throws EntityNotFoundException If the gate pass with the given ID is not found.
     */
    public GatePassDTO getGatePassById(Long id) throws EntityNotFoundException {
        GatePass gatePass = findAccessibleGatePassById(id);
        return mapToDTO(gatePass);
    }

    /**
     * Retrieves all gate passes.
     *
     * @return List of GatePassDTO containing all gate pass details.
     */
    public List<GatePassDTO> getAllGatePasses(LocalDate requestDate) {
        if (requestDate == null) {
            requestDate = LocalDate.now();
        }
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                    requestDate.atStartOfDay(),
                    requestDate.atTime(LocalTime.MAX)
            );
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                            requestDate.atStartOfDay(),
                            requestDate.atTime(LocalTime.MAX)
                    ).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream()
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Retrieves all gate passes with pagination.
     *
     * @param page The page number to retrieve.
     * @param size The number of records per page.
     * @return ContainWithPageInformation containing the list of gate passes and pagination details.
     */
    public ContainWithPageInformation getAllGatePassesPaginated(int page, int size, LocalDate requestDate) {
        if (requestDate == null) {
            requestDate = LocalDate.now();
        }
        LocalDateTime start = requestDate.atStartOfDay();
        LocalDateTime end = requestDate.atTime(LocalTime.MAX);
        if (isAdmin()) {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "arrivalDate"));
            Page<GatePass> gatePassPage = gatePassRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end, pageable);
            List<GatePassDTO> gatePassDTOs = gatePassPage.getContent().stream()
                    .map(this::mapToDTO)
                    .toList();
            return new ContainWithPageInformation(
                    gatePassDTOs,
                    new Pagination(gatePassPage.getNumber(), gatePassPage.getTotalElements(), gatePassPage.getTotalPages())
            );
        }
        List<Long> allowMillIds = getMills();
        List<GatePass> gatePasses = gatePassRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(gatePasses, page, size);
    }

    /**
     * Soft deletes a gate pass by its ID.
     *
     * @param id The ID of the gate pass to delete.
     * @return Boolean indicating the success of the delete operation.
     * @throws EntityNotFoundException If the gate pass with the given ID is not found.
     */
    @Transactional
    public Boolean deleteGatePass(Long id) throws EntityNotFoundException {
        GatePass gatePass = findAccessibleGatePassById(id);

        gatePass.setDeleted(true);
        gatePassRepo.save(gatePass);
        log.info("Gate pass deleted successfully with ID: {}", id);
        return true;
    }

    /**
     * Searches gate passes by truck number.
     *
     * @param truckNumber The truck number to search for.
     * @return List of GatePassDTO matching the truck number.
     */
    public List<GatePassDTO> searchByTruckNumber(String truckNumber) {
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber);
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream().map(this::mapToDTO).toList();
    }

    /**
     * Searches gate passes by invoice number.
     *
     * @param invoiceNumber The invoice number to search for.
     * @return List of GatePassDTO matching the invoice number.
     */
    public List<GatePassDTO> searchByInvoiceNumber(String invoiceNumber) {
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findByInvoiceNumberContainingIgnoreCaseAndDeletedFalse(invoiceNumber);
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findByInvoiceNumberContainingIgnoreCaseAndDeletedFalse(invoiceNumber).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream().map(this::mapToDTO).toList();
    }

    /**
     * Searches gate passes by supplier name.
     *
     * @param supplier The supplier name to search for.
     * @return List of GatePassDTO matching the supplier name.
     */
    public List<GatePassDTO> searchBySupplier(String supplier) {
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findBySupplierContainingIgnoreCaseAndDeletedFalse(supplier);
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findBySupplierContainingIgnoreCaseAndDeletedFalse(supplier).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream().map(this::mapToDTO).toList();
    }

    /**
     * Retrieves gate passes within a date range.
     *
     * @param startDate The start date of the range.
     * @param endDate   The end date of the range.
     * @return List of GatePassDTO within the date range.
     */
    public List<GatePassDTO> getGatePassesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findByArrivalDateBetweenAndDeletedFalse(startDate, endDate);
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findByArrivalDateBetweenAndDeletedFalse(startDate, endDate).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream().map(this::mapToDTO).toList();
    }

    /**
     * Retrieves gate passes by parking station.
     *
     * @param parkingStation The parking station to filter by.
     * @return List of GatePassDTO at the parking station.
     */
    public List<GatePassDTO> getGatePassesByParkingStation(String parkingStation) {
        List<GatePass> gatePasses;
        if (isAdmin()) {
            gatePasses = gatePassRepo.findByParkingStationAndDeletedFalse(parkingStation);
        } else {
            List<Long> allowMillIds = getMills();
            gatePasses = gatePassRepo.findByParkingStationAndDeletedFalse(parkingStation).stream()
                    .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                            && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return gatePasses.stream().map(this::mapToDTO).toList();
    }

    /**
     * Updates the fields of an existing gate pass entity.
     *
     * @param existingGatePass The existing gate pass entity.
     * @param requestDTO       The DTO containing updated values.
     */
    private void updateGatePassFields(GatePass existingGatePass, GatePassDTO requestDTO) {
        if (StringUtils.hasLength(requestDTO.getGatePassNumber())) {
            existingGatePass.setGatePassNumber(requestDTO.getGatePassNumber());
        }
        if (StringUtils.hasLength(requestDTO.getTruckNumber())) {
            existingGatePass.setTruckNumber(requestDTO.getTruckNumber());
        }
        if (StringUtils.hasLength(requestDTO.getTruckImage())) {
            existingGatePass.setTruckImage(requestDTO.getTruckImage());
        }
        if (Objects.nonNull(requestDTO.getArrivalDate())) {
            existingGatePass.setArrivalDate(requestDTO.getArrivalDate());
        }
        if (Objects.nonNull(requestDTO.getInTime())) {
            existingGatePass.setInTime(requestDTO.getInTime());
        }
        if (Objects.nonNull(requestDTO.getActualTime())) {
            existingGatePass.setActualTime(requestDTO.getActualTime());
        }
        if (Objects.nonNull(requestDTO.getExitDateTime())) {
            existingGatePass.setExitDateTime(requestDTO.getExitDateTime());
        }
        if (StringUtils.hasLength(requestDTO.getDriverName())) {
            existingGatePass.setDriverName(requestDTO.getDriverName());
        }
        if (StringUtils.hasLength(requestDTO.getDriverImage())) {
            existingGatePass.setDriverImage(requestDTO.getDriverImage());
        }
        if (StringUtils.hasLength(requestDTO.getInvoiceNumber())) {
            existingGatePass.setInvoiceNumber(requestDTO.getInvoiceNumber());
        }
        if (Objects.nonNull(requestDTO.getInvoiceDate())) {
            existingGatePass.setInvoiceDate(requestDTO.getInvoiceDate());
        }
        if (StringUtils.hasLength(requestDTO.getInvoiceImage())) {
            existingGatePass.setInvoiceImage(requestDTO.getInvoiceImage());
        }
        if (StringUtils.hasLength(requestDTO.getSupplier())) {
            existingGatePass.setSupplier(requestDTO.getSupplier());
        }
        if (Objects.nonNull(requestDTO.getWeight())) {
            existingGatePass.setWeight(requestDTO.getWeight());
        }
        if (StringUtils.hasLength(requestDTO.getWeightUnit())) {
            existingGatePass.setWeightUnit(requestDTO.getWeightUnit());
        }
        if (Objects.nonNull(requestDTO.getBags())) {
            existingGatePass.setBags(requestDTO.getBags());
        }
        if (Objects.nonNull(requestDTO.getFreightAmount())) {
            existingGatePass.setFreightAmount(requestDTO.getFreightAmount());
        }
        if (StringUtils.hasLength(requestDTO.getArrivalFrom())) {
            existingGatePass.setArrivalFrom(requestDTO.getArrivalFrom());
        }
        if (StringUtils.hasLength(requestDTO.getParkingStation())) {
            existingGatePass.setParkingStation(requestDTO.getParkingStation());
        }
        if (Objects.nonNull(requestDTO.getAssignedToSauda())) {
            existingGatePass.setAssignedToSauda(requestDTO.getAssignedToSauda());
        }
    }

    /**
     * Maps a GatePass entity to GatePassDTO.
     *
     * @param gatePass The GatePass entity to map.
     * @return GatePassDTO containing the mapped data.
     */
    private GatePassDTO mapToDTO(GatePass gatePass) {
        GatePassDTO dto = modelMapper.map(gatePass, GatePassDTO.class);

        if (Objects.isNull(dto.getInTime())) {
            dto.setInTime(gatePass.getArrivalDate());
        }
        if (Objects.isNull(dto.getActualTime())) {
            dto.setActualTime(Objects.requireNonNullElse(gatePass.getCreatedAt(), gatePass.getArrivalDate()));
        }

        dto.setExitDateTime(resolveExitDateTime(gatePass));

        populateSupplierEntity(dto, gatePass);

        return dto;
    }

    private void populateSupplierEntity(GatePassDTO dto, GatePass gatePass) {
        if (Objects.nonNull(gatePass.getSupplierEntity())) {
            dto.setSupplierEntity(modelMapper.map(gatePass.getSupplierEntity(), PartyDto.class));
            return;
        }
        if (Objects.nonNull(gatePass.getSupplierId())) {
            partyRepo.findByIdAndDeletedFalse(gatePass.getSupplierId())
                    .ifPresent(party -> dto.setSupplierEntity(modelMapper.map(party, PartyDto.class)));
        } else if (StringUtils.hasLength(gatePass.getSupplier())) {
            partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(gatePass.getSupplier())
                    .ifPresent(party -> dto.setSupplierEntity(modelMapper.map(party, PartyDto.class)));
        }
    }

    private LocalDateTime resolveExitDateTime(GatePass gatePass) {
        if (Objects.nonNull(gatePass.getExitDateTime())) {
            return gatePass.getExitDateTime();
        }
        if (!StringUtils.hasLength(gatePass.getTruckNumber())) {
            return null;
        }
        LocalDateTime from = Objects.requireNonNullElse(
                Objects.requireNonNullElse(gatePass.getInTime(), gatePass.getArrivalDate()),
                Objects.requireNonNullElse(gatePass.getCreatedAt(), LocalDateTime.now().minusYears(1))
        );
        return weightSyncRepo
                .findTopByTruckNumberIgnoreCaseAndTimestampGreaterThanEqualAndTareWeightGreaterThanAndDeletedFalseOrderByTimestampDesc(
                        gatePass.getTruckNumber().trim(),
                        from,
                        BigDecimal.ZERO
                )
                .map(WeightSync::getTimestamp)
                .orElse(null);
    }

    private boolean isAdmin() {
        return userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
    }

    private GatePass findAccessibleGatePassById(Long id) throws EntityNotFoundException {
        GatePass gatePass = gatePassRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(
                massagesUtil.languageProcess("GatePassService.gatePass.EntityNotFoundException.message", null)));
        if (!isAdmin()) {
            List<Long> allowMillIds = getMills();
            boolean accessible = Objects.nonNull(gatePass.getAssociatedMillIds())
                    && gatePass.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains);
            if (!accessible) {
                throw new EntityNotFoundException(
                        massagesUtil.languageProcess("GatePassService.gatePass.EntityNotFoundException.message", null));
            }
        }
        return gatePass;
    }

    /**
     * Retrieves all gate passes for the current user's associated mills.
     *
     * @return List of GatePassDTO containing all gate pass details for user's mills.
     */
    public List<GatePassDTO> getAllGatePassesByMill() {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findAllByDeletedFalse().stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Retrieves all gate passes with pagination for the current user's associated mills.
     *
     * @param page The page number to retrieve.
     * @param size The number of records per page.
     * @return ContainWithPageInformation containing the list of gate passes and pagination details.
     */
    public ContainWithPageInformation getAllGatePassesPaginatedByMill(int page, int size) {
        List<Long> allowMillIds = getMills();
        List<GatePass> gatePasses = gatePassRepo.findAllByDeletedFalse().stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(gatePasses, page, size);
    }

    /**
     * Searches gate passes by truck number for the current user's associated mills.
     *
     * @param truckNumber The truck number to search for.
     * @return List of GatePassDTO matching the truck number.
     */
    public List<GatePassDTO> searchByTruckNumberByMill(String truckNumber) {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Searches gate passes by invoice number for the current user's associated mills.
     *
     * @param invoiceNumber The invoice number to search for.
     * @return List of GatePassDTO matching the invoice number.
     */
    public List<GatePassDTO> searchByInvoiceNumberByMill(String invoiceNumber) {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findByInvoiceNumberContainingIgnoreCaseAndDeletedFalse(invoiceNumber).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Searches gate passes by supplier name for the current user's associated mills.
     *
     * @param supplier The supplier name to search for.
     * @return List of GatePassDTO matching the supplier name.
     */
    public List<GatePassDTO> searchBySupplierByMill(String supplier) {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findBySupplierContainingIgnoreCaseAndDeletedFalse(supplier).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Retrieves gate passes within a date range for the current user's associated mills.
     *
     * @param startDate The start date of the range.
     * @param endDate   The end date of the range.
     * @return List of GatePassDTO within the date range.
     */
    public List<GatePassDTO> getGatePassesByDateRangeByMill(LocalDateTime startDate, LocalDateTime endDate) {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findByArrivalDateBetweenAndDeletedFalse(startDate, endDate).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    /**
     * Retrieves gate passes within a date range with pagination for the current user's associated mills.
     *
     * @param startDate The start date of the range.
     * @param endDate   The end date of the range.
     * @param page      The page number to retrieve.
     * @param size      The number of records per page.
     * @return ContainWithPageInformation containing the list of gate passes and pagination details.
     */
    public ContainWithPageInformation getGatePassesByDateRangePaginatedByMill(LocalDateTime startDate, LocalDateTime endDate, int page, int size) {
        List<Long> allowMillIds = getMills();
        List<GatePass> gatePasses = gatePassRepo.findByArrivalDateBetweenAndDeletedFalse(startDate, endDate).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(gatePasses, page, size);
    }

    /**
     * Retrieves gate passes by parking station for the current user's associated mills.
     *
     * @param parkingStation The parking station to filter by.
     * @return List of GatePassDTO at the parking station.
     */
    public List<GatePassDTO> getGatePassesByParkingStationByMill(String parkingStation) {
        List<Long> allowMillIds = getMills();
        return gatePassRepo.findByParkingStationAndDeletedFalse(parkingStation).stream()
                .filter(gp -> Objects.nonNull(gp.getAssociatedMillIds())
                        && gp.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    private List<Long> getMills() {
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

    private Comparator<GatePass> arrivalDateDescComparator() {
        return Comparator.comparing(GatePass::getArrivalDate, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private ContainWithPageInformation buildPaginatedResponse(List<GatePass> gatePasses, int page, int size) {
        List<GatePass> sorted = gatePasses.stream().sorted(arrivalDateDescComparator()).toList();
        int totalElements = sorted.size();
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        List<GatePassDTO> gatePassDTOs = sorted.subList(fromIndex, toIndex).stream()
                .map(this::mapToDTO)
                .toList();
        return new ContainWithPageInformation(
                gatePassDTOs,
                new Pagination(page, totalElements, totalPages)
        );
    }

    /**
     * Generates a unique gate pass number.
     * Format: GP-YYYYMMDD-XXXX (where XXXX is a sequential number)
     *
     * @return Generated gate pass number.
     */
    private String generateGatePassNumber() {
        String datePrefix = "GP-" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));

        // Get the count of gate passes created today to generate sequential number
        long count = gatePassRepo.findAllByDeletedFalse().stream()
                .filter(gp -> gp.getGatePassNumber() != null && gp.getGatePassNumber().startsWith(datePrefix))
                .count();

        // Generate sequential number with padding
        String sequentialNumber = String.format("%04d", count + 1);

        return datePrefix + "-" + sequentialNumber;
    }
}

