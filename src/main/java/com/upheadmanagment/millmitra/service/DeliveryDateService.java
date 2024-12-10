package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryDateDTO;
import com.upheadmanagment.millmitra.entity.DeliveryDate;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.DeliveryDateRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DeliveryDateService {

    @Autowired
    DeliveryDateRepo deliveryDateRepo;

    @Autowired
    ModelMapper modelMapper;

//    create DeliveryDate
    public DeliveryDateDTO createDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {
        DeliveryDate deliveryDate = modelMapper.map(deliveryDateDTO, DeliveryDate.class);
//        if (deliveryDateRepo.existsById(deliveryDate.getId())) {
//            throw new InvalidArgumentException("DeliveryDate with ID " + deliveryDate.getId() + " already exists.");
//        }
        try {
            DeliveryDate savedDeliveryDate = deliveryDateRepo.save(deliveryDate);
            return modelMapper.map(savedDeliveryDate, DeliveryDateDTO.class);
        } catch (Exception e) {
            throw new AppException("Error while creating DeliveryDate.");
        }
    }

    // Get All DeliveryDate ---------------------------------------
//    public List<DeliveryDateDTO> getAllDeliveryDate() {
//        List<DeliveryDate> deliveryDates = deliveryDateRepo.findAll();
//        return deliveryDates.stream()
//                .map(deliveryDate -> modelMapper.map(deliveryDate, DeliveryDateDTO.class))
//                .collect(Collectors.toList());
//    }

    public Map<String, Object> getAllDeliveryDate(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<DeliveryDate> deliveryDates = deliveryDateRepo.findAll(pageable);
        // Convert data into DTOs
        List<DeliveryDateDTO> deliveryDateDTOs = deliveryDates.getContent().stream()
                .map(deliveryDate -> modelMapper.map(deliveryDate, DeliveryDateDTO.class))
                .collect(Collectors.toList());
        // Directly return response using Map.of()
        return Map.of(
                "currentPage", deliveryDates.getNumber() + 1,
                "totalPages", deliveryDates.getTotalPages(),
                "totalItems", deliveryDates.getTotalElements(),
                "content", deliveryDateDTOs
        );
    }





    // Update DeliveryDate ---------------------------------------
    public DeliveryDateDTO updateDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {
        DeliveryDate existingDeliveryDate = deliveryDateRepo.findById(deliveryDateDTO.getId())
                .orElseThrow(() -> new InvalidArgumentException("DeliveryDate not found for ID " + deliveryDateDTO.getId()));

        // Update fields
        existingDeliveryDate.setDeliveryDate(deliveryDateDTO.getDeliveryDate());

        try {
            DeliveryDate updatedDeliveryDate = deliveryDateRepo.save(existingDeliveryDate);
            return modelMapper.map(updatedDeliveryDate, DeliveryDateDTO.class);
        } catch (Exception e) {
            throw new AppException("Error while updating DeliveryDate.");
        }
    }

//Delete DeliveryDate
    public DeliveryDateDTO deleteDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException {

        DeliveryDate deliveryDate = deliveryDateRepo.findById(deliveryDateDTO.getId()).orElseThrow(() -> new InvalidArgumentException("DeliveryDate not found for ID" + deliveryDateDTO.getId()));
        deliveryDateRepo.delete(deliveryDate);

        return modelMapper.map(deliveryDate, DeliveryDateDTO.class) ;
    }



}
