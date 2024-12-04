package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ShipmentWeightDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.StateRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StateService {

    @Autowired
    private StateRepo stateRepo;

    @Autowired
    private ModelMapper modelMapper;

    // 1. Get All States
    public List<StateDTO> getAllStates() {
        List<State> states=stateRepo.findAll();
        return states.stream()
                .map(state -> modelMapper.map(state, StateDTO.class))
                .collect(Collectors.toList());
    }

    // 2. Create State
    public StateDTO createState(StateDTO stateDTO) throws AppException {
        if (stateRepo.findBystateName(stateDTO.getStateName()).isPresent()) {
            throw new AppException("State with the same name already exists");
        }
        State state = modelMapper.map(stateDTO, State.class);
        State savedState = stateRepo.save(state);
        return modelMapper.map(savedState, StateDTO.class);
    }

    // 3. Delete State
    public StateDTO deleteState(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findById(stateDTO.id)
                .orElseThrow(() -> new EntityNotFoundException("State not found with ID: " + stateDTO.id));
        stateRepo.delete(state);
        return modelMapper.map(state,StateDTO.class);
    }

    // 4. Edit State by ID
    public StateDTO editState(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findById(stateDTO.id)
                .orElseThrow(() -> new EntityNotFoundException("State not found with ID: " + stateDTO.id));
        state.setStateName(stateDTO.getStateName());
        State updatedState = stateRepo.save(state);
        return modelMapper.map(updatedState, StateDTO.class);
    }
}
