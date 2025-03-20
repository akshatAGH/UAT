package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.ExMillPriceBookDTO;
import com.upheadmanagment.millmitra.dto.FreightDTO;
import com.upheadmanagment.millmitra.dto.records.FreightResponse;
import com.upheadmanagment.millmitra.dto.records.FreightResponseFormat;
import com.upheadmanagment.millmitra.dto.records.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.entity.Freight;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.Region;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.FreightRepo;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.RegionRepo;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightService {

    @Autowired
    private FreightRepo freightRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private RegionService regionService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private FirebaseService firebaseService;

    // Create Freight data
    @Transactional
    public FreightDTO createFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (!regionRepo.existsByIdAndDeletedFalse(Objects.requireNonNull(freightDTO.getRegionId())))
            throw new EntityNotFoundException(massagesUtil.languageProcess("FreightService.createFreight.EntityNotFoundException.message", null));

        if (!millRepo.existsByIdAndDeletedFalse((Objects.requireNonNull(freightDTO.getMillId()))))
            throw new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null));

        if (freightRepo.existsByRegionIdAndMillIdAndDeletedFalse(freightDTO.getRegionId(), freightDTO.getMillId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("FreightService.createFreight.InvalidArgumentException.message", null));
        }
        Freight freight = freightRepo.findByRegionIdAndMillIdAndDeletedTrue(freightDTO.getRegionId(), freightDTO.getMillId())
                .orElse(Freight.builder()
                        .regionId(freightDTO.getRegionId())
                        .millId(freightDTO.getMillId())
                        .build());

        PartialUpdateUtil.updateIfNotNull(Objects.requireNonNullElse(freightDTO.getAmountPerQuintal(), BigDecimal.ZERO), freight::setAmountPerQuintal);
        freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        freight.setDeleted(false);
        freight = freightRepo.save(freight);
        return mapFromFreightEntity(freight);
    }

    @Transactional
    public FreightDTO updateFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (freightDTO.getId() == null || freightDTO.getId() <= 0) {
            return createFreight(freightDTO);
        } else {
            Freight freight = freightRepo.findByIdAndDeletedFalse(freightDTO.getId())
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FreightService.updateFreight.EntityNotFoundException.message", null)));

            PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
            PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
            PartialUpdateUtil.updateIfNotNull(freightDTO.getMillId(), freight::setMillId);

            freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));

            Freight updatedFreight = freightRepo.save(freight);
            return mapFromFreightEntity(updatedFreight);
        }
    }

    @Transactional
    public List<FreightDTO> bulkUpdateFreight(List<FreightDTO> freightList) {
        List<FreightDTO> updatedFreightList = new ArrayList<>();
        for (FreightDTO freightDTO : freightList) {
            if (freightDTO.getId() == null || freightDTO.getId() <= 0) {
                try {
                    FreightDTO freightDTO1 = createFreight(freightDTO);
                    updatedFreightList.add(freightDTO1);
                } catch (EntityNotFoundException | InvalidArgumentException ignored) {
                }
            } else {
                Optional<Freight> freightOptional = freightRepo.findByIdAndDeletedFalse(freightDTO.getId());
                Freight freight;
                if (freightOptional.isPresent()) {
                    freight = freightOptional.get();
                } else {
                    continue;
                }
                PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
                PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
                PartialUpdateUtil.updateIfNotNull(freightDTO.getMillId(), freight::setMillId);
                freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
                Freight updatedFreight = freightRepo.save(freight);
                updatedFreightList.add(mapFromFreightEntity(updatedFreight));
            }
        }
        sendFreightUpdateNotification(updatedFreightList);
        return updatedFreightList;
    }

    public ResponseWithLastUpdate<FreightResponseFormat> getFreightWithFormat() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<FreightResponseFormat> freightResponseFormats = new ArrayList<>();
        List<Region> regions = regionRepo.findAllByDeletedFalse();
        List<Mill> mills;
        if (authUserDetails.getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(authUserDetails.getMills());
        }
        AtomicInteger index = new AtomicInteger(1);
        mills.forEach(
                mill -> {
                    List<FreightResponse> freightResponses = new ArrayList<>();
                    regions.forEach(region -> {
                        Freight freight = freightRepo.findByRegionIdAndMillIdAndDeletedFalse(region.getId(), mill.getId()).orElse(Freight.builder().build());
                        freightResponses.add(new FreightResponse(
                                index.getAndIncrement(),
                                freight.getId(),
                                region.getId(),
                                LanguageDetect.getFieldValue(region, "regionName"),
                                mill.getId(),
                                Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO),
                                Objects.requireNonNullElse(freight.getAmountPerBag(), BigDecimal.ZERO)
                        ));
                    });
                    freightResponseFormats.add(new FreightResponseFormat(
                            mill.getId(),
                            LanguageDetect.getFieldValue(mill, "millName"),
                            freightResponses
                    ));
                });
        return new ResponseWithLastUpdate<>(
                freightResponseFormats,
                freightRepo.findLastUpdateTime()
        );
    }

    public ResponseWithLastUpdate<FreightDTO> getFreight() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<FreightDTO> freightDTOS = freightRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills()).stream()
                .map(freight -> {
                    FreightDTO dto = mapFromFreightEntity(freight);
                    if (freight.getRegionId() != null) {
                        Region region = regionRepo.findById(freight.getRegionId()).orElse(null);
                        dto.setRegion(regionService.mapFromRegionEntity(region));
                    }
                    return dto;
                })
                .collect(Collectors.toList());
        LocalDateTime lastUpdateTime = freightRepo.findLastUpdateTime();
        return new ResponseWithLastUpdate<>(
                freightDTOS,
                lastUpdateTime
        );
    }

    @Transactional
    public FreightDTO deleteFreight(Long id) throws EntityNotFoundException {
        Freight freight = freightRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FreightService.deleteFreight.EntityNotFoundException.message", null)));

        freight.setDeleted(true);
        Freight updatedFreight = freightRepo.save(freight);
        return mapFromFreightEntity(updatedFreight);
    }

    public FreightDTO mapFromFreightEntity(Freight freight) {
        if (freight == null) {
            return null;
        }
        FreightDTO response = modelMapper.map(freight, FreightDTO.class);
        if (freight.getRegionId() != null) {
            response.setRegion(regionService.mapFromRegionEntity(regionRepo.findById(freight.getRegionId()).orElse(null)));
        }
        if (freight.getMillId() != null) {
            response.setMill(millService.mapFromMillEntity(millRepo.findById(freight.getMillId()).orElse(null)));
        }
        return response;
    }

    @Async
    protected void sendFreightUpdateNotification(List<FreightDTO> freightDTOList) {
        Set<Long> millIds = freightDTOList.stream()
                .map(FreightDTO::getMillId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> millNames = millRepo.findAllById(millIds).stream()
                .map(Mill::getMillName)
                .toList();
        firebaseService.sendNotification(
                "Freight prices updated",
                String.format("Freight prices have been updated for %s",  StringUtils.hasLength(String.join(", ", millNames))? String.join(", ", millNames) : "--"),
                "dashboard",
                Roles.SALE_MANAGER,
                Map.of(
                        "index", "0"
                )

        );
    }
}
