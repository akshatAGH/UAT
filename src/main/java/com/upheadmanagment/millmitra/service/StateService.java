package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.StateRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StateService {

    @Autowired
    private StateRepo stateRepo;

    @Autowired
    private ModelMapper modelMapper;

    // 1. Get All States
//    public List<StateDTO> getAllStates() {
//        List<State> states = stateRepo.findAll();
//        return states.stream()
//                .map(state -> modelMapper.map(state, StateDTO.class))
//                .collect(Collectors.toList());
//    }

    public Map<String, Object> getAllStates(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<State> statePage = stateRepo.findAll(pageable);
        // Convert each State entity to StateDTO
        List<StateDTO> stateDTOs = statePage.getContent().stream()
                .map(state -> modelMapper.map(state, StateDTO.class))
                .collect(Collectors.toList());
        // Return response as a Map
        return Map.of(
                "Content", stateDTOs,
                "currentPage", statePage.getNumber() + 1, // Increment to make it 1-based
                "totalItems", statePage.getTotalElements(),
                "totalPages", statePage.getTotalPages()
        );
    }


    // 2. Create State
    public StateDTO createState(StateDTO stateDTO) throws InvalidArgumentException {
        if (stateRepo.existsByStateName(stateDTO.getStateName())) {
            throw new InvalidArgumentException("State with the same name already exists");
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
        return modelMapper.map(state, StateDTO.class);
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
