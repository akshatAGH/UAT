package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ReportDTO;
import com.upheadmanagment.millmitra.dto.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReportingService {

    @Autowired
    private SaudaBookRepo saudaBookRepo;

    @Autowired
    private ShipmentRepo shipmentRepo;

    @Autowired
    private ModelMapper modelMapper;

    /**
     * @param startDate   Start date for filtering SaudaBooks.
     * @param endDate     End date for filtering SaudaBooks.
     * @param brokerId    Broker ID to filter SaudaBooks.
     * @param saudaStatus Status to exclude from the report.
     * @return ReportDTO containing summary and details.
     */
    public ReportDTO generateReport(LocalDateTime startDate, LocalDateTime endDate, Long brokerId, SaudaStatus saudaStatus) {
        List<SaudaBook> saudaBooks = saudaBookRepo.findAllByDateRangeAndBrokerIdAndStatusNot(startDate, endDate, brokerId, saudaStatus);

        List<Shipment> shipments = shipmentRepo.findAllBySaudaBookIds(
                saudaBooks.stream().map(SaudaBook::getId).collect(Collectors.toList())
        );

        List<SaudaBookDTO> saudaBookReport = saudaBooks.stream()
                .map(saudaBook -> modelMapper.map(saudaBook, SaudaBookDTO.class))
                .collect(Collectors.toList());

        List<ShipmentDTO> shipmentReport = shipments.stream()
                .map(shipment -> modelMapper.map(shipment, ShipmentDTO.class))
                .collect(Collectors.toList());

        Map<LocalDateTime, Map<SaudaBookDTO, List<ShipmentDTO>>> groupedReport = groupBySaudaAndDate(saudaBookReport, shipmentReport);

        int totalTrucks = saudaBooks.stream().mapToInt(SaudaBook::getTruck).sum();
        BigDecimal totalQuantity = saudaBooks.stream()
                .map(SaudaBook::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ReportDTO.builder()
                .saudaBookReport(saudaBookReport)
                .shipmentReport(shipmentReport)
                .totalTrucks(totalTrucks)
                .totalQuantity(totalQuantity)
                .build();
    }

    /**
     * @param saudaBookReport List of SaudaBookDTO.
     * @param shipmentReport  List of ShipmentDTO.
     * @return Grouped data map.
     */
    private Map<LocalDateTime, Map<SaudaBookDTO, List<ShipmentDTO>>> groupBySaudaAndDate(
            List<SaudaBookDTO> saudaBookReport, List<ShipmentDTO> shipmentReport) {

        Map<Long, List<ShipmentDTO>> shipmentsBySaudaId = shipmentReport.stream()
                .collect(Collectors.groupingBy(ShipmentDTO::getSaudaId));

        return saudaBookReport.stream()
                .collect(Collectors.groupingBy(
                        SaudaBookDTO::getExpectedDeliveryDate,
                        Collectors.toMap(
                                sauda -> sauda,
                                sauda -> shipmentsBySaudaId.getOrDefault(sauda.getId(), Collections.emptyList())
                        )
                ));
    }
}
