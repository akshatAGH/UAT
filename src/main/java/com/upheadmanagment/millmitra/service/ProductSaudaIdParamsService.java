package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductSaudaIdParamsDTO;
import com.upheadmanagment.millmitra.entity.ProductSaudaIdParams;
import com.upheadmanagment.millmitra.enums.Separator;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ProductSaudaIdParamsRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class ProductSaudaIdParamsService {

    @Autowired
    private ProductSaudaIdParamsRepo productSaudaIdParamsRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    public ProductSaudaIdParamsDTO createProductSaudaIdParams(ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws AppException, InvalidArgumentException {
        if (!isValidSuffixFiledType(productSaudaIdParamsDTO.getSuffix()) || !isValidSuffixFiledType(productSaudaIdParamsDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Suffix-or-RandomValue.message",null));//Invalid Suffix or RandomValue
        }
        if (!validSeparator(productSaudaIdParamsDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Separator.message",null));//Invalid Separator

        }

        ProductSaudaIdParams productSaudaIdParams = modelMapper.map(productSaudaIdParamsDTO, ProductSaudaIdParams.class);
        productSaudaIdParams.setFieldSeparator(Separator.valueOf(productSaudaIdParamsDTO.getFieldSeparator().name()));

        try {
            productSaudaIdParams = productSaudaIdParamsRepo.save(productSaudaIdParams);
        } catch (Exception e) {
            log.error("Error while saving ProductSaudaIdParams", e);
            throw new AppException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.AppException.message", null));//Error while saving ProductSaudaIdParams

        }
        return modelMapper.map(productSaudaIdParams, ProductSaudaIdParamsDTO.class);
    }

    public List<ProductSaudaIdParamsDTO> getAllProductSaudaIdParams() {
        return productSaudaIdParamsRepo.findAllByDeletedFalse().stream()
                .map(entity -> modelMapper.map(entity, ProductSaudaIdParamsDTO.class))
                .toList();
    }

    public ProductSaudaIdParamsDTO updateProductSaudaIdParams(ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        ProductSaudaIdParams existingEntity = productSaudaIdParamsRepo.findById(productSaudaIdParamsDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductSaudaIdParamsService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        if (!isValidSuffixFiledType(productSaudaIdParamsDTO.getSuffix()) || !isValidSuffixFiledType(productSaudaIdParamsDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Suffix-or-RandomValue.message",null));//Invalid Suffix or RandomValue
        }
        if (!validSeparator(productSaudaIdParamsDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Separator.message",null));//Invalid Separator

        }

        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getPrefix(), existingEntity::setPrefix);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getRandomValue(), existingEntity::setRandomValue);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getSuffix(), existingEntity::setSuffix);
        PartialUpdateUtil.updateIfNotNull(Separator.valueOf(productSaudaIdParamsDTO.getFieldSeparator().name()), existingEntity::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getSuffixLength(), existingEntity::setSuffixLength);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getValueLength(), existingEntity::setValueLength);
        existingEntity.setLastSuffixSequence(null);

        try {
            existingEntity = productSaudaIdParamsRepo.save(existingEntity);
        } catch (Exception e) {
            log.error("Error while updating ProductSuadaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("ProductSuadaIdParameterService.updateProductSaudaIdParams.AppException.message", null));
        }

        return modelMapper.map(existingEntity, ProductSaudaIdParamsDTO.class);
    }

    public void deleteProductSaudaIdParams(Long id) throws EntityNotFoundException {
        ProductSaudaIdParams productSaudaIdParams = productSaudaIdParamsRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductSaudaIdParamsService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        productSaudaIdParams.setDeleted(true);
        productSaudaIdParamsRepo.save(productSaudaIdParams);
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
