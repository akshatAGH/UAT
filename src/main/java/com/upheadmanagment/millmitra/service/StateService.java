package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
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
    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All States
    public List<StateDTO> getAllStates() {
        List<State> states = stateRepo.findAll();
        return states.stream()
                .map(state -> modelMapper.map(state, StateDTO.class))
                .collect(Collectors.toList());
    }

    // 2. Create State
    public StateDTO createState(StateDTO stateDTO) throws InvalidArgumentException, MissingHeaderException {
        if (stateRepo.existsByStateNameIgnoreCase(stateDTO.getStateName())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("StateService.createState.InvalidArgumentException.message", null));
        }
        State state = modelMapper.map(stateDTO, State.class);
        State savedState = stateRepo.save(state);
        return modelMapper.map(savedState, StateDTO.class);
    }

    // 3. Delete State
    public StateDTO deleteState(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findById(stateDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });
        stateRepo.delete(state);
        return modelMapper.map(state, StateDTO.class);
    }

    // 4. Edit State by ID
    public StateDTO editState(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findById(stateDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });
        state.setStateName(stateDTO.getStateName());
        State updatedState = stateRepo.save(state);
        return modelMapper.map(updatedState, StateDTO.class);
    }
}
