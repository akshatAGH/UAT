package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.FreightDTO;
import com.upheadmanagment.millmitra.dto.records.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.entity.Freight;
import com.upheadmanagment.millmitra.entity.Region;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.FreightRepo;
import com.upheadmanagment.millmitra.repository.RegionRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightService {

    @Autowired
    private FreightRepo freightRepo;

    @Autowired
    private StateRepo stateRepo;

    @Autowired
    private RegionRepo regionRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private StateService stateService;

    @Autowired
    private RegionService regionService;

    @Autowired
    private MassagesUtil massagesUtil;

    // Create Freight data
    @Transactional
    public FreightDTO createFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
//        if (freightDTO.getStateId() != null) {
//            stateRepo.findById(freightDTO.getStateId())
//                    .orElseThrow(() -> {
//                        try {
//                            return new EntityNotFoundException(massagesUtil.languageProcess("FreightService.createFreight.EntityNotFoundException.message", null));
//                        } catch (InvalidArgumentException e) {
//                            throw new RuntimeException(e);
//                        }
//                    });
//        }
//        if (freightRepo.existsByStateIdAndDeletedFalse(freightDTO.getStateId())) {
//            throw new InvalidArgumentException(massagesUtil.languageProcess("FreightService.createFreight.InvalidArgumentException.message", null));
//        }
//        Freight freight = Freight.builder()
//                .amountPerQuintal(freightDTO.getAmountPerQuintal())
//                .stateId(freightDTO.getStateId())
//                .build();
        if (freightDTO.getRegionId() != null) {
            regionRepo.findById(freightDTO.getRegionId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("FreightService.createFreight.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        if (freightRepo.existsByRegionIdAndDeletedFalse(freightDTO.getRegionId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("FreightService.createFreight.InvalidArgumentException.message", null));
        }
        Freight freight = Freight.builder()
                .amountPerQuintal(freightDTO.getAmountPerQuintal())
                .regionId(freightDTO.getRegionId())
                .build();

        freight.setAmountPerBag(freight.getAmountPerQuintal() != null ? freight.getAmountPerQuintal().divide(new BigDecimal(100), 3, RoundingMode.HALF_UP) : null);

        freight = freightRepo.save(freight);
        return mapFromEntity(freight);
    }

    @Transactional
    public FreightDTO updateFreight(FreightDTO freightDTO) throws EntityNotFoundException {
        Freight freight = freightRepo.findByIdAndDeletedFalse(freightDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("FreightService.updateFreight.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
        PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
//        PartialUpdateUtil.updateIfNotNull(freightDTO.getStateId(), freight::setStateId);

        freight.setAmountPerBag(freight.getAmountPerQuintal() != null ? freight.getAmountPerQuintal().divide(new BigDecimal(100), 3, RoundingMode.HALF_UP) : null);

        Freight updatedFreight = freightRepo.save(freight);
        return mapFromEntity(updatedFreight);
    }

    @Transactional
    public List<FreightDTO> bulkUpdateFreight(List<FreightDTO> freightList) {
        List<FreightDTO> updatedFreightList = new ArrayList<>();
        for (FreightDTO freightDTO : freightList) {
            Optional<Freight> freightOptional = freightRepo.findByIdAndDeletedFalse(freightDTO.getId());
            Freight freight;
            if (freightOptional.isPresent()) {
                freight = freightOptional.get();
            } else {
                continue;
            }
            PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
            PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
            // PartialUpdateUtil.updateIfNotNull(freightDTO.getStateId(), freight::setStateId);
            freight.setAmountPerBag(freight.getAmountPerQuintal() != null ? freight.getAmountPerQuintal().divide(new BigDecimal(100), 3, RoundingMode.DOWN) : null);
            Freight updatedFreight = freightRepo.save(freight);
            updatedFreightList.add(mapFromEntity(updatedFreight));
        }
        return updatedFreightList;
    }

    public ResponseWithLastUpdate<FreightDTO> getFreight() {
        List<FreightDTO> freightDTOS = freightRepo.findAllByDeletedFalse().stream()
                .map(freight -> {
                    FreightDTO dto = mapFromEntity(freight);
                    if (freight.getRegionId() != null) {
                        Region region = regionRepo.findById(freight.getRegionId()).orElse(null);
                        dto.setRegion(region != null ? regionService.mapFromEntity(region) : null);
                    }
//                    if (freight.getStateId() != null) {
//                        State state = stateRepo.findById(freight.getStateId()).orElse(null);
//                        dto.setState(state != null ? stateService.mapFromEntity(state) : null);
//                    }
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
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("FreightService.deleteFreight.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        freight.setDeleted(true);
        Freight updatedFreight = freightRepo.save(freight);
        return mapFromEntity(updatedFreight);
    }

    public FreightDTO mapFromEntity(Freight freight) {
        FreightDTO response = modelMapper.map(freight, FreightDTO.class);
        if (freight.getRegionId() != null) {
            response.setRegion(regionService.mapFromEntity(regionRepo.findById(freight.getRegionId()).orElse(Region.builder().build())));
        }
//        if (freight.getStateId() != null) {
//            response.setState(stateService.mapFromEntity(stateRepo.findById(freight.getStateId()).orElse(State.builder().build())));
//        }
        return response;
    }
}
