package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RequisitionIdParameterDTO;
import com.upheadmanagment.millmitra.entity.RequisitionIdParameter;
import com.upheadmanagment.millmitra.enums.Separator;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.RequisitionIdParameterRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class RequisitionIdParameterService {

    @Autowired
    private RequisitionIdParameterRepo requisitionIdParameterRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    public RequisitionIdParameterDTO createRequisitionIdParameter(RequisitionIdParameterDTO requisitionIdParameterDTO) throws AppException, InvalidArgumentException {
        if (!isValidSuffixFiledType(requisitionIdParameterDTO.getSuffix()) || !isValidSuffixFiledType(requisitionIdParameterDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Suffix-or-RandomValue.message", null));
        }
        if (!validSeparator(requisitionIdParameterDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Separator.message", null));
        }

        RequisitionIdParameter requisitionIdParameter = modelMapper.map(requisitionIdParameterDTO, RequisitionIdParameter.class);
        requisitionIdParameter.setFieldSeparator(Separator.valueOf(requisitionIdParameterDTO.getFieldSeparator().name()));

        try {
            requisitionIdParameter = requisitionIdParameterRepo.save(requisitionIdParameter);
        } catch (Exception e) {
            log.error("Error while saving RequisitionIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("RequisitionIdParameterService.create.AppException.message", null));
        }
        return modelMapper.map(requisitionIdParameter, RequisitionIdParameterDTO.class);
    }

    public List<RequisitionIdParameterDTO> getAllRequisitionIdParameters() {
        return requisitionIdParameterRepo.findAll().stream()
                .map(entity -> modelMapper.map(entity, RequisitionIdParameterDTO.class))
                .toList();
    }

    public RequisitionIdParameterDTO updateRequisitionIdParameter(RequisitionIdParameterDTO requisitionIdParameterDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        RequisitionIdParameter existingEntity = requisitionIdParameterRepo.findById(requisitionIdParameterDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("RequisitionIdParameterService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        if (!isValidSuffixFiledType(requisitionIdParameterDTO.getSuffix()) || !isValidSuffixFiledType(requisitionIdParameterDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Suffix-or-RandomValue.message", null));
        }
        if (!validSeparator(requisitionIdParameterDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Separator.message", null));
        }

        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getPrefix(), existingEntity::setPrefix);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getRandomValue(), existingEntity::setRandomValue);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getSuffix(), existingEntity::setSuffix);
        PartialUpdateUtil.updateIfNotNull(Separator.valueOf(requisitionIdParameterDTO.getFieldSeparator().name()), existingEntity::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getSuffixLength(), existingEntity::setSuffixLength);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getValueLength(), existingEntity::setValueLength);
        existingEntity.setLastSuffixSequence(null);

        try {
            existingEntity = requisitionIdParameterRepo.save(existingEntity);
        } catch (Exception e) {
            log.error("Error while updating RequisitionIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("RequisitionIdParameterService.create.AppException.message", null));
        }

        return modelMapper.map(existingEntity, RequisitionIdParameterDTO.class);
    }

    public void deleteRequisitionIdParameter(Long id) throws EntityNotFoundException {
        RequisitionIdParameter requisitionIdParameter = requisitionIdParameterRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("RequisitionIdParameterService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        requisitionIdParameterRepo.delete(requisitionIdParameter);
    }

    private boolean validSeparator(Separator separatorValue) {
        for (Separator separator : Separator.values()) {
            if (separator.equals(separatorValue)) {
                return true;
            }
        }
        return false;
    }

    private boolean isValidSuffixFiledType(SuffixFiledType suffixValue) {
        for (SuffixFiledType suffixFiledType : SuffixFiledType.values()) {
            if (suffixFiledType.equals(suffixValue)) {
                return true;
            }
        }
        return false;
    }
}
