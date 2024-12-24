package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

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
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private InwardWeightRepo inwardWeightRepo;


    public InboundingDTO saveProductDetails(InboundingDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InboundDetails inboundDetails = modelMapper.map(requestDTO, InboundDetails.class);

            try {
                inboundDetails = inboundDetailsRepo.save(inboundDetails);
                InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
                return inboundingDTO;
            } catch (Exception e) {
                log.error("Error while Onboarding of product details", e);
                throw new AppException(massagesUtil.languageProcess("InboundService.saveProductDetails.AppException.message", null));
            }
        }
    }

    public InboundingDTO updateInboundDetails(Long id, InboundingDTO requestDTO) throws EntityNotFoundException, InvalidArgumentException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(id).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        Broker broker = brokerRepo.findById(requestDTO.getBrokerId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.BrokerNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        QualityCheckReport initialQualityCheckReport = qualityCheckReportRepo.findById(requestDTO.getInitialQualityCheckReportId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InitialQualityCheckReportNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        QualityCheckReport intermediateQualityCheckReport = qualityCheckReportRepo.findById(requestDTO.getIntermediateQualityCheckReportId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.IntermediateQualityCheckReportNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        Shipment shipment = shipmentRepo.findById(requestDTO.getShipmentId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.ShipmentNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        SaudaBook saudaBook = saudaBookRepo.findById(requestDTO.getSaudaId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.SaudaNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        InwardWeight inwardWeight = inwardWeightRepo.findById(requestDTO.getInwardWeightId()).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InwardWeightNotFound.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        inboundDetails.setBrokerId(broker.getId());
        inboundDetails.setShipmentId(shipment.getId());
        inboundDetails.setSaudaId(saudaBook.getId());
        inboundDetails.setInwardWeightId(inwardWeight.getId());
        inboundDetails.setInitialQualityCheckReportId(initialQualityCheckReport.getId());
        inboundDetails.setIntermediateQualityCheckReportId(intermediateQualityCheckReport.getId());
        inboundDetails.setSaudaStatus(requestDTO.getSaudaStatus());

        try {
            inboundDetails = inboundDetailsRepo.save(inboundDetails);
            return modelMapper.map(inboundDetails, InboundingDTO.class);
        } catch (Exception e) {
            log.error("Error while updating product details", e);
            throw new InvalidArgumentException(massagesUtil.languageProcess("InboundService.updateInboundDetails.InvalidArgumentException.message", null));
        }
    }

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
        mapRelatedEntitiesToDTO(inboundDetails, dto);
        return dto;
    }

    private void mapRelatedEntitiesToDTO(InboundDetails inboundDetails, InboundingDTO dto) {
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).ifPresent(broker -> dto.setBroker(modelMapper.map(broker, BrokerDTO.class)));
        }
        if (inboundDetails.getShipmentId() != null) {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> dto.setShipment(modelMapper.map(shipment, ShipmentDTO.class)));
        }
        if (inboundDetails.getSaudaId() != null) {
            saudaBookRepo.findById(inboundDetails.getSaudaId()).ifPresent(sauda -> dto.setSauda(modelMapper.map(sauda, SaudaBookDTO.class)));
        }
        if (inboundDetails.getInitialQualityCheckReportId() != null) {
            qualityCheckReportRepo.findById(inboundDetails.getInitialQualityCheckReportId()).ifPresent(report -> dto.setInitialQualityCheckReport(modelMapper.map(report, QualityCheckReportDTO.class)));
        }
        if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
            qualityCheckReportRepo.findById(inboundDetails.getIntermediateQualityCheckReportId()).ifPresent(report -> dto.setIntermediateQualityCheckReport(modelMapper.map(report, QualityCheckReportDTO.class)));
        }
        if (inboundDetails.getInwardWeightId() != null) {
            inwardWeightRepo.findById(inboundDetails.getInwardWeightId()).ifPresent(weight -> dto.setInwardWeight(modelMapper.map(weight, InwardWeightDTO.class)));
        }
    }
}
