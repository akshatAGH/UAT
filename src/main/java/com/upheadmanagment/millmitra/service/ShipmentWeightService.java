package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ShipmentWeightDTO;
import com.upheadmanagment.millmitra.entity.ShipmentWeight;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ShipmentWeightRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ShipmentWeightService {

    @Autowired
    ShipmentWeightRepo shipmentWeightRepo;

    @Autowired
    ModelMapper modelMapper;


    // Create ShipmentWeight ---------------------------------------
    public ShipmentWeightDTO createShipmentWeight(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException, AppException {
        ShipmentWeight shipmentWeight = modelMapper.map(shipmentWeightDTO, ShipmentWeight.class);

        // Check if a shipment with the same shipment ID and type already exists
        if (shipmentWeightRepo.ShipmentWeighrtExist (shipmentWeight.getShipmentId())) {
            throw new InvalidArgumentException("ShipmentWeight with ID " + shipmentWeight.getShipmentId() + " already exists.");
        }
        try {
            ShipmentWeight savedShipmentWeight = shipmentWeightRepo.save(shipmentWeight);
            return modelMapper.map(savedShipmentWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException("Error while creating ShipmentWeight.");
        }
    }

    // Get All ShipmentWeights ---------------------------------------
    public List<ShipmentWeightDTO> getAllShipmentWeights() {
        List<ShipmentWeight> shipmentWeights = shipmentWeightRepo.findAll();
        return shipmentWeights.stream()
                .map(shipmentWeight -> modelMapper.map(shipmentWeight, ShipmentWeightDTO.class))
                .collect(Collectors.toList());
    }


    // Update ShipmentWeight ---------------------------------------
    public ShipmentWeightDTO updateShipmentWeight(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException, AppException {
        ShipmentWeight existingShipmentWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getId())
                .orElseThrow(() -> new InvalidArgumentException("ShipmentWeight not found for ID " + shipmentWeightDTO.getId()));

        // Update fields
        existingShipmentWeight.setShipmentId(shipmentWeightDTO.getShipmentId());
        existingShipmentWeight.setShipmentWeightType(shipmentWeightDTO.getShipmentWeightType());
        existingShipmentWeight.setWeightTime(shipmentWeightDTO.getWeightTime());

        try {
            ShipmentWeight updatedShipmentWeight = shipmentWeightRepo.save(existingShipmentWeight);
            return modelMapper.map(updatedShipmentWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException("Error while updating ShipmentWeight.");
        }
    }


    public ShipmentWeightDTO deleteShipmentWeightData(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException {

        ShipmentWeight shipmentWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getShipmentId()).orElseThrow(() -> new InvalidArgumentException("ShipmentWeight not found for ID" + shipmentWeightDTO.getShipmentId()));
        shipmentWeightRepo.delete(shipmentWeight);

        return modelMapper.map(shipmentWeight, ShipmentWeightDTO.class) ;
    }

}
