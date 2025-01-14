package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.FreightDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.Freight;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.FreightRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightService {

    @Autowired
    private FreightRepo freightRepo;

    @Autowired
    private StateRepo stateRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private StateService stateService;

    @Autowired
    private MassagesUtil massagesUtil;

    // Create Freight data
    @Transactional
    public FreightDTO createFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (freightDTO.getStateId() != null) {
            stateRepo.findById(freightDTO.getStateId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("FreightService.createFreight.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        if (freightRepo.existsByStateIdAndDeletedFalse(freightDTO.getStateId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("FreightService.createFreight.InvalidArgumentException.message", null));
        }
        Freight freight = Freight.builder()
                .amountPerQuintal(freightDTO.getAmountPerQuintal())
                .stateId(freightDTO.getStateId())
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
        PartialUpdateUtil.updateIfNotNull(freightDTO.getStateId(), freight::setStateId);

        freight.setAmountPerBag(freight.getAmountPerQuintal() != null ? freight.getAmountPerQuintal().divide(new BigDecimal(100), 3, RoundingMode.HALF_UP) : null);

        Freight updatedFreight = freightRepo.save(freight);
        return mapFromEntity(updatedFreight);
    }

    public ContainWithPageInformation getFreight(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Freight> freightPage = freightRepo.findAllByDeletedFalse(pageable);

        List<FreightDTO> freightDTOS = freightPage.getContent().stream()
                .map(freight -> {
                    FreightDTO dto = mapFromEntity(freight);
                    if (freight.getStateId() != null) {
                        State state = stateRepo.findById(freight.getStateId()).orElse(null);
                        dto.setState(state != null ? stateService.mapFromEntity(state) : null);
                    }
                    return dto;
                })
                .collect(Collectors.toList());
        return new ContainWithPageInformation(
                freightDTOS,
                new Pagination(freightPage.getNumber(), freightPage.getTotalElements(), freightPage.getTotalPages())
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
        if (freight.getStateId() != null) {
            response.setState(stateService.mapFromEntity(stateRepo.findById(freight.getStateId()).orElse(State.builder().build())));
        }
        return response;
    }
}
