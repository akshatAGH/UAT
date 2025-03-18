package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.UnloadingReportDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class UnloadingReportService extends BaseService {

    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private WeightAndBagMarginPriceRepo weightAndBagMarginPriceRepo;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private QualityCheckService qualityCheckService;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private InwardWeightRepo inwardWeightRepo;
    
    // Create UnloadingReport data ---------------------------------------
    public UnloadingReportDTO createUnloadingReport(UnloadingReportDTO unloadingReportDTO) throws InvalidArgumentException, AppException {
        UnloadingReport unloadingReport = modelMapper.map(unloadingReportDTO, UnloadingReport.class);
        if (unloadingReportRepo.unloadingReportExists(unloadingReport.getId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UnloadingReportService.createUnloadingReport.InvalidArgumentException.message", null));
        }
        try {
            UnloadingReport savedReport = unloadingReportRepo.save(unloadingReport);
            return modelMapper.map(savedReport, UnloadingReportDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("UnloadingReportService.createUnloadingReport.AppException.message", null));
        }
    }

    public ContainWithPageInformation getUnloadingReports(int page, int size) {
        // Create a Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<UnloadingReport> reportPage = unloadingReportRepo.findByDeletedFalse(pageable);

        // Convert each UnloadingReport entity to UnloadingReportDTO
        List<UnloadingReportDTO> reportDTOS = reportPage.getContent().stream()
                .map(report -> modelMapper.map(report, UnloadingReportDTO.class))
                .collect(Collectors.toList());

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                reportDTOS,
                new Pagination(reportPage.getNumber(), reportPage.getTotalElements(), reportPage.getTotalPages())
        );
    }

    public UnloadingReportDTO updateUnloadingReport(UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException {
        UnloadingReport oldReportData = unloadingReportRepo.findById(unloadingReportDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null)));

        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality1(), oldReportData::setJuteQuality1);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality2(), oldReportData::setJuteQuality2);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality3(), oldReportData::setJuteQuality3);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getDankiDamage(), oldReportData::setDankiDamage);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getReza(), oldReportData::setReza);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getMixedBags(), oldReportData::setMixedBags);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getPlasticBags(), oldReportData::setPlasticBags);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getTotalBags(), oldReportData::setTotalBags);

        int count = (int) Stream.of(oldReportData.getPlasticBags(), oldReportData.getMixedBags(), oldReportData.getDankiDamage(), oldReportData.getReza()).filter(e -> {
            if (e != null) {
                return e > 0;
            }
            return false;
        }).count();
        inboundDetailsRepo.findIdByUnloadingReportId(oldReportData.getId()).ifPresent(
                id -> inboundDetailsRepo.updateClaimCount(id, count)
        );

        UnloadingReport updatedReport = unloadingReportRepo.save(oldReportData);
        sendUnloadingComplete(updatedReport.getId(), userAuthProvider.getUserDetails().getMills());
        sendUnloadingCompleteToPurchaseExecutive(updatedReport.getId(), userAuthProvider.getUserDetails().getMills());
        return modelMapper.map(updatedReport, UnloadingReportDTO.class);
    }

    public UnloadingReportDTO deleteUnloadingReport(Long id) throws EntityNotFoundException {

        UnloadingReport unloadingReport = unloadingReportRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null)));
        unloadingReport.setDeleted(true);
        unloadingReportRepo.save(unloadingReport);
        return modelMapper.map(unloadingReport, UnloadingReportDTO.class);
    }

    @Async
    protected void sendUnloadingComplete(Long unloadReportId, List<Long> mills) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findByUnloadingReportId(unloadReportId).orElse(InboundDetails.builder().build());
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaEntity).ifPresent(inboundingDTO::setSauda);

            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "Bag Unloading report updated",
                        String.format("Bag unloading report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification: {}", e.getMessage());
        }
    }

    @Async
    protected void sendUnloadingCompleteToPurchaseExecutive(Long unloadReportId, List<Long> mills) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findByUnloadingReportId(unloadReportId).orElse(InboundDetails.builder().build());
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaEntity).ifPresent(inboundingDTO::setSauda);

            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "Bag Unloading report updated",
                        String.format("Bag unloading report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification to purchase executive: {}", e.getMessage());
        }
    }

    @Async
    protected void sendDamageClaimRequire(Long unloadReportId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findByUnloadingReportId(unloadReportId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding) && Objects.nonNull(inboundDetails))
                firebaseService.sendNotification(
                        "Damage claim required",
                        String.format("Damaged bags detected for %s from %s. Enter claims.",
                                StringUtils.hasLength(inbounding.getShipment().getTruckNumber()) ? inbounding.getShipment().getTruckNumber() : "--",
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending InwardWeightComplete notification shortage requirement", e);
        }
    }
}
