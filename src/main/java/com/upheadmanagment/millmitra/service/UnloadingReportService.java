package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.UnloadingReportDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.dto.records.QCAmount;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.entity.UnloadingReport;
import com.upheadmanagment.millmitra.entity.WeightAndBagMarginPrice;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.UnloadingReportRepo;
import com.upheadmanagment.millmitra.repository.WeightAndBagMarginPriceRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class UnloadingReportService {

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

    private static List<QCAmount> getQcAmounts(UnloadingReport unloadingReport, WeightAndBagMarginPrice weightAndBagMarginPrice) {
        List<QCAmount> suggestedAmount = new ArrayList<>();
        if (unloadingReport.getDankiDamage() != null)
            suggestedAmount.add(new QCAmount(
                    "dankiDamage",
                    true,
                    weightAndBagMarginPrice.getDankiDamageMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getDankiDamage())),
                    unloadingReport.getDankiDamageAcceptedAmount()));
        else
            suggestedAmount.add(new QCAmount(
                    "dankiDamage",
                    false,
                    weightAndBagMarginPrice.getDankiDamageMarginPrice(),
                    unloadingReport.getDankiDamageAcceptedAmount()));
        if (unloadingReport.getReza() != null)
            suggestedAmount.add(new QCAmount(
                    "reza",
                    true,
                    weightAndBagMarginPrice.getRezaMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getReza())),
                    unloadingReport.getRezaAcceptedAmount()));
        else
            suggestedAmount.add(new QCAmount(
                    "reza",
                    false,
                    weightAndBagMarginPrice.getRezaMarginPrice(),
                    unloadingReport.getRezaAcceptedAmount()));
        if (unloadingReport.getMixedBags() != null)
            suggestedAmount.add(new QCAmount(
                    "mixedBags",
                    true,
                    weightAndBagMarginPrice.getMixedBagsMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getMixedBags())),
                    unloadingReport.getMixedBagsAcceptedAmount()));
        else
            suggestedAmount.add(new QCAmount(
                    "mixedBags",
                    false,
                    weightAndBagMarginPrice.getMixedBagsMarginPrice(),
                    unloadingReport.getMixedBagsAcceptedAmount()));
        if (unloadingReport.getPlasticBags() != null)
            suggestedAmount.add(new QCAmount(
                    "plasticBags",
                    true,
                    weightAndBagMarginPrice.getPlasticBagsMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getPlasticBags())),
                    unloadingReport.getPlasticBagsAcceptedAmount()));
        else
            suggestedAmount.add(new QCAmount(
                    "plasticBags",
                    false,
                    weightAndBagMarginPrice.getPlasticBagsMarginPrice(),
                    unloadingReport.getPlasticBagsAcceptedAmount()));
        return suggestedAmount;
    }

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

    // Get all UnloadingReports with pagination
    public ContainWithPageInformation getUnloadingReports(int page, int size) {
        // Create Pageable object for pagination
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

    //    Delete UnloadingReport data---------------------------------------

    //    Update UnloadingReport -------------------------------
    public UnloadingReportDTO updateUnloadingReport(UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException {
        UnloadingReport oldReportData = unloadingReportRepo.findById(unloadingReportDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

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
        return modelMapper.map(updatedReport, UnloadingReportDTO.class);
    }

    public UnloadingReportDTO deleteUnloadingReport(Long id) throws EntityNotFoundException {

        UnloadingReport unloadingReport = unloadingReportRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        unloadingReport.setDeleted(true);
        unloadingReportRepo.save(unloadingReport);
        return modelMapper.map(unloadingReport, UnloadingReportDTO.class);
    }

    public UnloadingReportDTO mapToInwardEntity(UnloadingReport unloadingReport) {
        Shipment shipment = unloadingReport.getShipmentId() != null
                ? shipmentRepo.findById(unloadingReport.getShipmentId()).orElse(Shipment.builder().bags(0).build())
                : Shipment.builder().bags(0).build();
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findAll().stream().findFirst()
                .orElse(WeightAndBagMarginPrice.builder()
                        .dankiDamageMarginPrice(BigDecimal.ZERO)
                        .rezaMarginPrice(BigDecimal.ZERO)
                        .mixedBagsMarginPrice(BigDecimal.ZERO)
                        .plasticBagsMarginPrice(BigDecimal.ZERO)
                        .build());

        List<QCAmount> suggestedAmount = getQcAmounts(unloadingReport, weightAndBagMarginPrice);

        UnloadingReportDTO response = modelMapper.map(unloadingReport, UnloadingReportDTO.class);
        response.setSuggestedAmounts(suggestedAmount);
        if (shipment.getBags() == null || unloadingReport.getTotalBags() == null) {
            response.setIsClaimed(false);
            response.setBagDifference(null);
        } else {
            if (shipment.getBags() > unloadingReport.getTotalBags()) {
                response.setIsClaimed(true);
                response.setBagDifference(shipment.getBags() - unloadingReport.getTotalBags());
            } else {
                response.setIsClaimed(false);
                response.setBagDifference(0L);
            }
        }
        return response;
    }
}
