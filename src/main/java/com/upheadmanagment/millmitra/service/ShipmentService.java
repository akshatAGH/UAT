package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.Party;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.PartyRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.FileUtilsService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MillRepo millRepo;

    @Transactional
    public ShipmentDTO saveShipment(ShipmentDTO requestDTO) throws AppException {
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
        try {
            inboundService.saveProductDetails(inboundingDTO);
        } catch (Exception e) {
            log.error("Error while saving inbound details", e);
            shipmentRepo.delete(shipment);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message", null));
        }
        notificationSendToPurchaseHead(shipment, userAuthProvider.getUserDetails().getMills());
        notificationSendToPurchaseExecutive(shipment);
        notificationSendToLabTechnician(shipment);
        return modelMapper.map(shipment, ShipmentDTO.class);
    }

    @Transactional
    public ShipmentDTO updateShipment(Long shipmentId, ShipmentDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Shipment shipment = shipmentRepo.findById(shipmentId).orElseThrow(() ->
                new EntityNotFoundException(massagesUtil.languageProcess(
                        "ShipmentService.updateShipment.EntityNotFoundException.message", null)));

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

        return modelMapper.map(shipment, ShipmentDTO.class);
    }

    @Async
    public void notificationSendToPurchaseHead(Shipment shipment, List<Long> millIds) {
        firebaseService.sendNotification(
                "New truck has entered the mill",
                String.format("%s from %s has entered %s mill",
                        shipment.getTruckNumber(),
                        StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                shipment.getSupplier() :
                                Objects.nonNull(shipment.getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                        Objects.nonNull(shipment.getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                        Objects.requireNonNullElse(
                                millIds.isEmpty() ? "" :
                                        millRepo.findById(millIds.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                ),
                "dashboard",
                Roles.PURCHASE_HEAD,
                Map.of("index", "0", "subindex", "1")
        );
    }

    @Async
    public void notificationSendToPurchaseExecutive(Shipment shipment) {
        firebaseService.sendNotification(
                "New truck has entered the mill",
                String.format("%s from %s has entered mill",
                        shipment.getTruckNumber(),
                        StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                shipment.getSupplier() :
                                Objects.nonNull(shipment.getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                        Objects.nonNull(shipment.getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : ""
                ),
                "dashboard",
                Roles.PURCHASE_EXECUTIVE,
                Map.of("index", "0", "subindex", "1")
        );
    }

    @Async
    public void notificationSendToLabTechnician(Shipment shipment) {
        firebaseService.sendNotification(
                "New Truck arrived for QC test",
                String.format("%s at parking dock",
                        shipment.getTruckNumber()
                ),
                "dashboard",
                Roles.PURCHASE_EXECUTIVE,
                Map.of("index", "0", "subindex", "1")
        );
    }
}
