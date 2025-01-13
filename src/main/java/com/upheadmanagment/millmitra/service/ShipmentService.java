package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import com.upheadmanagment.millmitra.utils.FileUtilsService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;

@Slf4j
@Service
public class ShipmentService {

    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private FileUtilsService fileUtilsService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private InboundService inboundService;

    @Transactional
    public ShipmentDTO saveShipment(ShipmentDTO requestDTO) throws AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Shipment shipment = modelMapper.map(requestDTO, Shipment.class);
        shipment.setArrivalDate(LocalDateTime.now());
        try {
            if (!StringUtils.hasLength(shipment.getTruckImage())) {
                shipment.setTruckImage(baseUrl + "/media/truck.png");
            }
            shipment = shipmentRepo.save(shipment);
        } catch (Exception e) {
            log.error("Error while saving shipment", e);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message", null));
        }
        InboundingDTO inboundingDTO = InboundingDTO.builder()
                .shipmentId(shipment.getId())
                .brokerId(requestDTO.getBrokerId())
                .partyId(requestDTO.getPartyId())
                .saudaId(requestDTO.getSaudaId())
                .saudaStatus(SaudaStatus.QC_NOT_STARTED)
                .build();
        try{
            inboundService.saveProductDetails(inboundingDTO);
        } catch (Exception e) {
            log.error("Error while saving inbound details", e);
            shipmentRepo.delete(shipment);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message", null));
        }
        return modelMapper.map(shipment, ShipmentDTO.class);
    }

    @Transactional
    public ShipmentDTO updateShipment(Long shipmentId, ShipmentDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Shipment shipment = shipmentRepo.findById(shipmentId).orElseThrow(() ->
        {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess(
                        "ShipmentService.updateShipment.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        modelMapper.map(requestDTO, shipment);
        shipment.setArrivalDate(LocalDateTime.now());

        try {
            if (!StringUtils.hasLength(shipment.getTruckImage())) {
                shipment.setTruckImage(baseUrl + "/media/truck.png");
            }
            shipment = shipmentRepo.save(shipment);
            return modelMapper.map(shipment, ShipmentDTO.class);
        } catch (Exception e) {
            log.error("Error while updating shipment", e);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.updateShipment.AppException.message", null));
        }
    }

    public ShipmentDTO mapFromShipmentEntity(Shipment shipment) {
        ShipmentDTO response = modelMapper.map(shipment, ShipmentDTO.class);

        return response;
    }
}
