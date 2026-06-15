/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dispatch;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchTruckEntryDTO;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchTruckEntry;
import com.upheadmanagment.millmitra.entity.sync.WeightSync;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchTruckEntryRepo;
import com.upheadmanagment.millmitra.repository.sync.WeightSyncRepo;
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
public class DispatchTruckEntryService {

    @Autowired
    private DispatchTruckEntryRepo dispatchTruckEntryRepo;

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

    @Transactional
    public DispatchTruckEntryDTO createDispatchTruckEntry(DispatchTruckEntryDTO requestDTO) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        try {
            DispatchTruckEntry entry = modelMapper.map(requestDTO, DispatchTruckEntry.class);

            if (!StringUtils.hasLength(entry.getEntryNumber())) {
                entry.setEntryNumber(generateEntryNumber());
            }

            if (StringUtils.hasLength(entry.getCustomer())) {
                DispatchTruckEntry finalEntry = entry;
                partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(entry.getCustomer()).ifPresent(
                        party -> finalEntry.setCustomerId(party.getId())
                );
            }

            if (Objects.isNull(entry.getEntryDate())) {
                entry.setEntryDate(LocalDateTime.now());
            }

            if (Objects.isNull(entry.getInTime())) {
                entry.setInTime(entry.getEntryDate());
            }

            if (Objects.isNull(entry.getActualTime())) {
                entry.setActualTime(LocalDateTime.now());
            }

            if (!StringUtils.hasLength(entry.getTruckImage())) {
                entry.setTruckImage(baseUrl + "/media/truck.png");
            }

            entry.setAssignedToDispatch(Boolean.TRUE.equals(requestDTO.getAssignedToDispatch()));

            entry = dispatchTruckEntryRepo.save(entry);
            log.info("Dispatch truck entry created successfully with ID: {}", entry.getId());
            return mapToDTO(entry);
        } catch (Exception e) {
            log.error("Error while saving dispatch truck entry", e);
            throw new AppException(massagesUtil.languageProcess("DispatchTruckEntryService.create.AppException.message", null));
        }
    }

    @Transactional
    public DispatchTruckEntryDTO updateDispatchTruckEntry(Long id, DispatchTruckEntryDTO requestDTO) throws EntityNotFoundException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();

        DispatchTruckEntry existingEntry = findAccessibleEntryById(id);

        try {
            updateEntryFields(existingEntry, requestDTO);

            if (StringUtils.hasLength(existingEntry.getCustomer())) {
                DispatchTruckEntry finalEntry = existingEntry;
                partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(existingEntry.getCustomer()).ifPresent(
                        party -> finalEntry.setCustomerId(party.getId())
                );
            }

            if (!StringUtils.hasLength(existingEntry.getTruckImage())) {
                existingEntry.setTruckImage(baseUrl + "/media/truck.png");
            }

            existingEntry = dispatchTruckEntryRepo.save(existingEntry);
            log.info("Dispatch truck entry updated successfully with ID: {}", existingEntry.getId());
            return mapToDTO(existingEntry);
        } catch (Exception e) {
            log.error("Error while updating dispatch truck entry", e);
            throw new AppException(massagesUtil.languageProcess("DispatchTruckEntryService.update.AppException.message", null));
        }
    }

    public DispatchTruckEntryDTO getDispatchTruckEntryById(Long id) throws EntityNotFoundException {
        DispatchTruckEntry entry = findAccessibleEntryById(id);
        return mapToDTO(entry);
    }

    public List<DispatchTruckEntryDTO> getAllDispatchTruckEntries(LocalDate requestDate) {
        if (requestDate == null) {
            requestDate = LocalDate.now();
        }
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                    requestDate.atStartOfDay(),
                    requestDate.atTime(LocalTime.MAX)
            );
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                            requestDate.atStartOfDay(),
                            requestDate.atTime(LocalTime.MAX)
                    ).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream()
                .map(this::mapToDTO)
                .toList();
    }

    public ContainWithPageInformation getAllDispatchTruckEntriesPaginated(int page, int size, LocalDate requestDate) {
        if (requestDate == null) {
            requestDate = LocalDate.now();
        }
        LocalDateTime start = requestDate.atStartOfDay();
        LocalDateTime end = requestDate.atTime(LocalTime.MAX);
        if (isAdmin()) {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "entryDate"));
            Page<DispatchTruckEntry> entryPage = dispatchTruckEntryRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end, pageable);
            List<DispatchTruckEntryDTO> entryDTOs = entryPage.getContent().stream()
                    .map(this::mapToDTO)
                    .toList();
            return new ContainWithPageInformation(
                    entryDTOs,
                    new Pagination(entryPage.getNumber(), entryPage.getTotalElements(), entryPage.getTotalPages())
            );
        }
        List<Long> allowMillIds = getMills();
        List<DispatchTruckEntry> entries = dispatchTruckEntryRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(entries, page, size);
    }

    @Transactional
    public Boolean deleteDispatchTruckEntry(Long id) throws EntityNotFoundException {
        DispatchTruckEntry entry = findAccessibleEntryById(id);
        entry.setDeleted(true);
        dispatchTruckEntryRepo.save(entry);
        log.info("Dispatch truck entry deleted successfully with ID: {}", id);
        return true;
    }

    public List<DispatchTruckEntryDTO> searchByTruckNumber(String truckNumber) {
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber);
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream().map(this::mapToDTO).toList();
    }

    public List<DispatchTruckEntryDTO> searchByChallanNumber(String challanNumber) {
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findByChallanNumberContainingIgnoreCaseAndDeletedFalse(challanNumber);
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findByChallanNumberContainingIgnoreCaseAndDeletedFalse(challanNumber).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream().map(this::mapToDTO).toList();
    }

    public List<DispatchTruckEntryDTO> searchByCustomer(String customer) {
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findByCustomerContainingIgnoreCaseAndDeletedFalse(customer);
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findByCustomerContainingIgnoreCaseAndDeletedFalse(customer).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream().map(this::mapToDTO).toList();
    }

    public List<DispatchTruckEntryDTO> getDispatchTruckEntriesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findByEntryDateBetweenAndDeletedFalse(startDate, endDate);
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findByEntryDateBetweenAndDeletedFalse(startDate, endDate).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream().map(this::mapToDTO).toList();
    }

    public List<DispatchTruckEntryDTO> getDispatchTruckEntriesByParkingStation(String parkingStation) {
        List<DispatchTruckEntry> entries;
        if (isAdmin()) {
            entries = dispatchTruckEntryRepo.findByParkingStationAndDeletedFalse(parkingStation);
        } else {
            List<Long> allowMillIds = getMills();
            entries = dispatchTruckEntryRepo.findByParkingStationAndDeletedFalse(parkingStation).stream()
                    .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                            && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                    .toList();
        }
        return entries.stream().map(this::mapToDTO).toList();
    }

    public List<DispatchTruckEntryDTO> getAllDispatchTruckEntriesByMill() {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findAllByDeletedFalse().stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    public ContainWithPageInformation getAllDispatchTruckEntriesPaginatedByMill(int page, int size) {
        List<Long> allowMillIds = getMills();
        List<DispatchTruckEntry> entries = dispatchTruckEntryRepo.findAllByDeletedFalse().stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(entries, page, size);
    }

    public List<DispatchTruckEntryDTO> searchByTruckNumberByMill(String truckNumber) {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findByTruckNumberContainingIgnoreCaseAndDeletedFalse(truckNumber).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    public List<DispatchTruckEntryDTO> searchByChallanNumberByMill(String challanNumber) {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findByChallanNumberContainingIgnoreCaseAndDeletedFalse(challanNumber).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    public List<DispatchTruckEntryDTO> searchByCustomerByMill(String customer) {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findByCustomerContainingIgnoreCaseAndDeletedFalse(customer).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    public List<DispatchTruckEntryDTO> getDispatchTruckEntriesByDateRangeByMill(LocalDateTime startDate, LocalDateTime endDate) {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findByEntryDateBetweenAndDeletedFalse(startDate, endDate).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    public ContainWithPageInformation getDispatchTruckEntriesByDateRangePaginatedByMill(LocalDateTime startDate, LocalDateTime endDate, int page, int size) {
        List<Long> allowMillIds = getMills();
        List<DispatchTruckEntry> entries = dispatchTruckEntryRepo.findByEntryDateBetweenAndDeletedFalse(startDate, endDate).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .toList();
        return buildPaginatedResponse(entries, page, size);
    }

    public List<DispatchTruckEntryDTO> getDispatchTruckEntriesByParkingStationByMill(String parkingStation) {
        List<Long> allowMillIds = getMills();
        return dispatchTruckEntryRepo.findByParkingStationAndDeletedFalse(parkingStation).stream()
                .filter(entry -> Objects.nonNull(entry.getAssociatedMillIds())
                        && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains))
                .map(this::mapToDTO)
                .toList();
    }

    private void updateEntryFields(DispatchTruckEntry existingEntry, DispatchTruckEntryDTO requestDTO) {
        if (StringUtils.hasLength(requestDTO.getEntryNumber())) {
            existingEntry.setEntryNumber(requestDTO.getEntryNumber());
        }
        if (StringUtils.hasLength(requestDTO.getTruckNumber())) {
            existingEntry.setTruckNumber(requestDTO.getTruckNumber());
        }
        if (StringUtils.hasLength(requestDTO.getTruckImage())) {
            existingEntry.setTruckImage(requestDTO.getTruckImage());
        }
        if (Objects.nonNull(requestDTO.getEntryDate())) {
            existingEntry.setEntryDate(requestDTO.getEntryDate());
        }
        if (Objects.nonNull(requestDTO.getInTime())) {
            existingEntry.setInTime(requestDTO.getInTime());
        }
        if (Objects.nonNull(requestDTO.getActualTime())) {
            existingEntry.setActualTime(requestDTO.getActualTime());
        }
        if (Objects.nonNull(requestDTO.getExitDateTime())) {
            existingEntry.setExitDateTime(requestDTO.getExitDateTime());
        }
        if (StringUtils.hasLength(requestDTO.getDriverName())) {
            existingEntry.setDriverName(requestDTO.getDriverName());
        }
        if (StringUtils.hasLength(requestDTO.getDriverImage())) {
            existingEntry.setDriverImage(requestDTO.getDriverImage());
        }
        if (StringUtils.hasLength(requestDTO.getChallanNumber())) {
            existingEntry.setChallanNumber(requestDTO.getChallanNumber());
        }
        if (Objects.nonNull(requestDTO.getChallanId())) {
            existingEntry.setChallanId(requestDTO.getChallanId());
        }
        if (Objects.nonNull(requestDTO.getDispatchId())) {
            existingEntry.setDispatchId(requestDTO.getDispatchId());
        }
        if (StringUtils.hasLength(requestDTO.getInvoiceNumber())) {
            existingEntry.setInvoiceNumber(requestDTO.getInvoiceNumber());
        }
        if (Objects.nonNull(requestDTO.getInvoiceDate())) {
            existingEntry.setInvoiceDate(requestDTO.getInvoiceDate());
        }
        if (StringUtils.hasLength(requestDTO.getInvoiceImage())) {
            existingEntry.setInvoiceImage(requestDTO.getInvoiceImage());
        }
        if (StringUtils.hasLength(requestDTO.getCustomer())) {
            existingEntry.setCustomer(requestDTO.getCustomer());
        }
        if (Objects.nonNull(requestDTO.getWeight())) {
            existingEntry.setWeight(requestDTO.getWeight());
        }
        if (StringUtils.hasLength(requestDTO.getWeightUnit())) {
            existingEntry.setWeightUnit(requestDTO.getWeightUnit());
        }
        if (Objects.nonNull(requestDTO.getBags())) {
            existingEntry.setBags(requestDTO.getBags());
        }
        if (Objects.nonNull(requestDTO.getFreightAmount())) {
            existingEntry.setFreightAmount(requestDTO.getFreightAmount());
        }
        if (StringUtils.hasLength(requestDTO.getDestination())) {
            existingEntry.setDestination(requestDTO.getDestination());
        }
        if (StringUtils.hasLength(requestDTO.getParkingStation())) {
            existingEntry.setParkingStation(requestDTO.getParkingStation());
        }
        if (Objects.nonNull(requestDTO.getAssignedToDispatch())) {
            existingEntry.setAssignedToDispatch(requestDTO.getAssignedToDispatch());
        }
    }

    private DispatchTruckEntryDTO mapToDTO(DispatchTruckEntry entry) {
        DispatchTruckEntryDTO dto = modelMapper.map(entry, DispatchTruckEntryDTO.class);

        if (Objects.isNull(dto.getInTime())) {
            dto.setInTime(entry.getEntryDate());
        }
        if (Objects.isNull(dto.getActualTime())) {
            dto.setActualTime(Objects.requireNonNullElse(entry.getCreatedAt(), entry.getEntryDate()));
        }

        dto.setExitDateTime(resolveExitDateTime(entry));
        populateCustomerEntity(dto, entry);

        return dto;
    }

    private void populateCustomerEntity(DispatchTruckEntryDTO dto, DispatchTruckEntry entry) {
        if (Objects.nonNull(entry.getCustomerEntity())) {
            dto.setCustomerEntity(modelMapper.map(entry.getCustomerEntity(), PartyDto.class));
            return;
        }
        if (Objects.nonNull(entry.getCustomerId())) {
            partyRepo.findByIdAndDeletedFalse(entry.getCustomerId())
                    .ifPresent(party -> dto.setCustomerEntity(modelMapper.map(party, PartyDto.class)));
        } else if (StringUtils.hasLength(entry.getCustomer())) {
            partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(entry.getCustomer())
                    .ifPresent(party -> dto.setCustomerEntity(modelMapper.map(party, PartyDto.class)));
        }
    }

    private LocalDateTime resolveExitDateTime(DispatchTruckEntry entry) {
        if (Objects.nonNull(entry.getExitDateTime())) {
            return entry.getExitDateTime();
        }
        if (!StringUtils.hasLength(entry.getTruckNumber())) {
            return null;
        }
        LocalDateTime from = Objects.requireNonNullElse(
                Objects.requireNonNullElse(entry.getInTime(), entry.getEntryDate()),
                Objects.requireNonNullElse(entry.getCreatedAt(), LocalDateTime.now().minusYears(1))
        );
        return weightSyncRepo
                .findTopByTruckNumberIgnoreCaseAndTimestampGreaterThanEqualAndTareWeightGreaterThanAndDeletedFalseOrderByTimestampDesc(
                        entry.getTruckNumber().trim(),
                        from,
                        BigDecimal.ZERO
                )
                .map(WeightSync::getTimestamp)
                .orElse(null);
    }

    private boolean isAdmin() {
        return userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
    }

    private DispatchTruckEntry findAccessibleEntryById(Long id) throws EntityNotFoundException {
        DispatchTruckEntry entry = dispatchTruckEntryRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(
                massagesUtil.languageProcess("DispatchTruckEntryService.entry.EntityNotFoundException.message", null)));
        if (!isAdmin()) {
            List<Long> allowMillIds = getMills();
            boolean accessible = Objects.nonNull(entry.getAssociatedMillIds())
                    && entry.getAssociatedMillIds().stream().anyMatch(allowMillIds::contains);
            if (!accessible) {
                throw new EntityNotFoundException(
                        massagesUtil.languageProcess("DispatchTruckEntryService.entry.EntityNotFoundException.message", null));
            }
        }
        return entry;
    }

    private List<Long> getMills() {
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

    private Comparator<DispatchTruckEntry> entryDateDescComparator() {
        return Comparator.comparing(DispatchTruckEntry::getEntryDate, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private ContainWithPageInformation buildPaginatedResponse(List<DispatchTruckEntry> entries, int page, int size) {
        List<DispatchTruckEntry> sorted = entries.stream().sorted(entryDateDescComparator()).toList();
        int totalElements = sorted.size();
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        List<DispatchTruckEntryDTO> entryDTOs = sorted.subList(fromIndex, toIndex).stream()
                .map(this::mapToDTO)
                .toList();
        return new ContainWithPageInformation(
                entryDTOs,
                new Pagination(page, totalElements, totalPages)
        );
    }

    private String generateEntryNumber() {
        String datePrefix = "DT-" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));

        long count = dispatchTruckEntryRepo.findAllByDeletedFalse().stream()
                .filter(entry -> entry.getEntryNumber() != null && entry.getEntryNumber().startsWith(datePrefix))
                .count();

        String sequentialNumber = String.format("%04d", count + 1);
        return datePrefix + "-" + sequentialNumber;
    }
}
