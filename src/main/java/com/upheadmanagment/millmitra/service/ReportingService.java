package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.GroupedReportDTO;
import com.upheadmanagment.millmitra.dto.ReportDTO;
import com.upheadmanagment.millmitra.dto.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReportingService extends BaseService {

    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private ShipmentService shipmentService;

    public List<GroupedReportDTO> generateGroupedSaudaReport(LocalDateTime startDate, LocalDateTime endDate) {
        List<SaudaBook> saudaBooks;
        if (startDate == null || endDate == null) {
            saudaBooks = saudaBookRepo.findAllByDeletedFalse().stream()
                    .filter(saudaBook -> !List.of(SaudaStatus.UNLOADING_COMPLETE, SaudaStatus.PAYMENT_COMPLETED, SaudaStatus.CLOSED)
                            .contains(saudaBook.getStatus()))
                    .toList();
        } else {
            saudaBooks = saudaBookRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate).stream()
                    .filter(saudaBook -> !List.of(SaudaStatus.UNLOADING_COMPLETE, SaudaStatus.PAYMENT_COMPLETED, SaudaStatus.CLOSED)
                            .contains(saudaBook.getStatus()))
                    .toList();
        }


        List<Shipment> shipments = shipmentRepo.findAllBySaudaBookIds(
                saudaBooks.stream().map(SaudaBook::getId).collect(Collectors.toList())
        );

        List<SaudaBookDTO> saudaBookDTOs = saudaBooks.stream()
                .map(saudaService::mapToSaudaEntity)
                .toList();

        List<ShipmentDTO> shipmentDTOs = shipments.stream()
                .map(super::mapFromShipmentEntity)
                .toList();

        return saudaBookDTOs.stream()
                .collect(Collectors.groupingBy(sauda -> sauda.getExpectedDeliveryDate().toLocalDate()))
                .entrySet()
                .stream()
                .map(entry -> {
                    LocalDate date = entry.getKey();
                    List<ReportDTO> information = entry.getValue().stream()
                            .map(sauda -> {
                                List<ShipmentDTO> saudaShipments = shipmentDTOs.stream()
                                        .filter(shipment -> shipment.getSaudaId().equals(sauda.getId()))
                                        .toList();
                                return ReportDTO.builder()
                                        .date(sauda.getExpectedDeliveryDate().toLocalDate())
                                        .sauda(sauda)
                                        .shipment(saudaShipments)
                                        .build();
                            })
                            .toList();
                    return GroupedReportDTO.builder()
                            .date(date)
                            .information(information)
                            .build();
                })
                .toList();
    }

}
