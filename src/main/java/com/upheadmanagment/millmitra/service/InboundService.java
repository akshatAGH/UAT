package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InboundService {

    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private InwardWeightRepo inwardWeightRepo;
    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private  BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private SaudaService saudaService;


    @Transactional
    public InboundingDTO saveProductDetails(InboundingDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InwardWeight inwardWeight = inwardWeightRepo.save(InwardWeight.builder()
                    .shipmentId(requestDTO.getShipmentId())
                    .SaudaId(requestDTO.getSaudaId())
                    .grossWeight(BigDecimal.ZERO)
                    .netWeight(BigDecimal.ZERO)
                    .tareWeight(BigDecimal.ZERO)
                    .build());

            UnloadingReport unloadingReport =unloadingReportRepo.save(UnloadingReport.builder()
                            .juteQuality1(0L)
                            .juteQuality2(0L)
                            .juteQuality3(0L)
                            .dankiDamage(0L)
                            .reza(0L)
                            .mixedBags(0L)
                            .totalBags(0L)
                    .build());

            InboundDetails inboundDetails = InboundDetails.builder()
                    .brokerId(requestDTO.getBrokerId())
                    .partyId(requestDTO.getPartyId())
                    .shipmentId(requestDTO.getShipmentId())
                    .saudaId(requestDTO.getSaudaId())
                    .inwardWeightId(inwardWeight.getId())
                    .initialQualityCheckReportId(requestDTO.getInitialQualityCheckReportId())
                    .intermediateQualityCheckReportId(requestDTO.getIntermediateQualityCheckReportId())
                    .unloadingReportId(unloadingReport.getId())
                    .saudaStatus(requestDTO.getSaudaStatus())
                    .build();

            inboundDetails = inboundDetailsRepo.save(inboundDetails);
            return modelMapper.map(inboundDetails, InboundingDTO.class);
        }
    }

    public InboundingDTO updateInboundDetails(Long id, InboundingDTO requestDTO) throws EntityNotFoundException, InvalidArgumentException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        if (requestDTO.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(requestDTO.getBrokerId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.BrokerNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(broker.getId(), inboundDetails::setBrokerId);
        }

        if (requestDTO.getInitialQualityCheckReportId() != null) {
            QualityCheckReport initialQualityCheckReport = qualityCheckReportRepo.findById(requestDTO.getInitialQualityCheckReportId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InitialQualityCheckReportNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(initialQualityCheckReport.getId(), inboundDetails::setInitialQualityCheckReportId);
        }

        if (requestDTO.getIntermediateQualityCheckReportId() != null) {
            QualityCheckReport intermediateQualityCheckReport = qualityCheckReportRepo.findById(requestDTO.getIntermediateQualityCheckReportId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.IntermediateQualityCheckReportNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(intermediateQualityCheckReport.getId(), inboundDetails::setIntermediateQualityCheckReportId);
        }

        if (requestDTO.getShipmentId() != null) {
            Shipment shipment = shipmentRepo.findById(requestDTO.getShipmentId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.ShipmentNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(shipment.getId(), inboundDetails::setShipmentId);
        }

        if (requestDTO.getSaudaId() != null) {
            SaudaBook saudaBook = saudaBookRepo.findById(requestDTO.getSaudaId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.SaudaNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(saudaBook.getId(), inboundDetails::setSaudaId);
        }

        if (requestDTO.getInwardWeightId() != null) {
            InwardWeight inwardWeight = inwardWeightRepo.findById(requestDTO.getInwardWeightId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InwardWeightNotFound.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            PartialUpdateUtil.updateIfNotNull(inwardWeight.getId(), inboundDetails::setInwardWeightId);
        }

        // Using PartialUpdateUtil to update fields if not null
       PartialUpdateUtil.updateIfNotNull(requestDTO.getSaudaStatus(), inboundDetails::setSaudaStatus);

        try {
            inboundDetails = inboundDetailsRepo.save(inboundDetails);
            return modelMapper.map(inboundDetails, InboundingDTO.class);
        } catch (Exception e) {
            log.error("Error while updating product details", e);
            throw new InvalidArgumentException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InvalidArgumentException.message", null));
        }
    }
    // TODO: Make a same using create add time basis take help from draft or bhaav get api @rohit changes group base on sauda id

    public List<InboundingDTO> getALlInboundDetails() {
        List<InboundDetails> inboundDetails = inboundDetailsRepo.findAll();
        return inboundDetails.stream().map(inboundDetails1 -> {
            InboundingDTO dto = modelMapper.map(inboundDetails1, InboundingDTO.class);
            mapRelatedEntitiesToDTO(inboundDetails1, dto);
            return dto;
        }).toList();
    }

    public InboundingDTO getInboundDetails(Long id) throws EntityNotFoundException, InvalidArgumentException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(id).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
        return mapRelatedEntitiesToDTO(inboundDetails, dto);
    }

    private InboundingDTO mapRelatedEntitiesToDTO(InboundDetails inboundDetails, InboundingDTO dto) {
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).ifPresent(broker -> dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntity(broker)));
        }
        if (inboundDetails.getPartyId() != null) {
            partyRepo.findById(inboundDetails.getPartyId()).ifPresent(party ->  dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(party)));
        }
        if (inboundDetails.getShipmentId() != null) {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> dto.setShipment(modelMapper.map(shipment, ShipmentDTO.class)));
        }
        if (inboundDetails.getSaudaId() != null) {
            saudaBookRepo.findById(inboundDetails.getSaudaId()).ifPresent(sauda -> dto.setSauda(modelMapper.map(sauda, SaudaBookDTO.class)));
        }
        if (inboundDetails.getInitialQualityCheckReportId() != null) {
            qualityCheckReportRepo.findById(inboundDetails.getInitialQualityCheckReportId()).ifPresentOrElse(report -> dto.setInitialQualityCheckReport(modelMapper.map(report, QualityCheckReportDTO.class)), () -> {
                dto.setInitialQualityCheckReport(QualityCheckReportDTO.builder().build());
            });
        } else {
            dto.setInitialQualityCheckReport(QualityCheckReportDTO.builder().build());
        }
        if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
            qualityCheckReportRepo.findById(inboundDetails.getIntermediateQualityCheckReportId()).ifPresentOrElse(report -> dto.setInitialQualityCheckReport(modelMapper.map(report, QualityCheckReportDTO.class)), () -> {
                dto.setInitialQualityCheckReport(QualityCheckReportDTO.builder().build());
            });
        } else {
            dto.setIntermediateQualityCheckReport(QualityCheckReportDTO.builder().build());
        }

        if (inboundDetails.getInwardWeightId() != null) {
            dto.setInwardWeight(inwardWeightRepo.findById(
                    inboundDetails.getInwardWeightId()).map(weight -> modelMapper.map(weight, InwardWeightDTO.class)).orElse(InwardWeightDTO.builder().grossWeight(BigDecimal.ZERO).netWeight(BigDecimal.ZERO).tareWeight(BigDecimal.ZERO).build()));
        } else {
            dto.setInwardWeight(InwardWeightDTO.builder().grossWeight(BigDecimal.ZERO).netWeight(BigDecimal.ZERO).tareWeight(BigDecimal.ZERO).build());
        }

        if (inboundDetails.getUnloadingReportId() != null) {
            unloadingReportRepo.findById(inboundDetails.getUnloadingReportId()).ifPresentOrElse(unloadingReport -> dto.setUnloadingReport(modelMapper.map(unloadingReport, UnloadingReportDTO.class)), () ->
                            dto.setUnloadingReport(UnloadingReportDTO.builder().build()));
        } else {
            dto.setUnloadingReport(UnloadingReportDTO.builder().build());
        }

        return dto;
    }


    public List<InboundResponseDTO> getInboundDetailsByDate(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();

        // Fetching all inbound details based on the provided date range
        Map<Long, List<InboundingDTO>> groupedBySaudaId = inboundDetailsRepo.findByCreatedAtBetween(
                dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(
                inboundDetails -> {
                    InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
                    return mapRelatedEntitiesToDTO(inboundDetails, dto);
                }).collect(Collectors.toList()).stream().collect(Collectors.groupingBy(InboundingDTO::getSaudaId));

        // Preparing the response list of InboundResponseDTO based on Sauda ID grouping
        return  groupedBySaudaId.entrySet().stream()
                .map(entry ->
                InboundResponseDTO.builder()
                        .inboundingDetails(entry.getValue())
                        .saudaBookDetails(saudaService.mapToSaudaEntity(saudaBookRepo.findById(entry.getKey()).orElse(SaudaBook.builder().build()))))
                ).;


    }

}
