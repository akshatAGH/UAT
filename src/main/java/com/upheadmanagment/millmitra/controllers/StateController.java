package com.upheadmanagment.millmitra.controllers;


import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.StateService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/state")
@Tag(name = "State APIs")
public class StateController {

    @Autowired
    StateService stateService;


//    public ResponseEntity<GlobalResponse<Object>> getAllStates() {
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        response.setData(stateService.getAllStates());
//        response.setStatus(HttpStatus.OK.value());
//        response.setMessage("State Fetch Successfully");
//        return ResponseEntity.ok(response);
//
//    }

    // 1. Get All States
    @HasRole({"ADMIN"})
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllStates(
            @RequestParam(defaultValue = "0", required = false) int page,
            @RequestParam(defaultValue = "10", required = false) int size) {
        // Call service method that returns Map<String, Object>
        Map<String, Object> statesResponse = stateService.getAllStates(page, size);
        // Create the response object
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(statesResponse);
        response.setMessage("States fetched successfully");
        response.setStatus(HttpStatus.OK.value());
        // Return the response wrapped in ResponseEntity
        return ResponseEntity.ok(response);
    }


    @HasRole({"ADMIN"})
    @PostMapping("/createState")
    public ResponseEntity<GlobalResponse<Object>> createState(@RequestBody StateDTO stateDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.createState(stateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("State created Successfully");
        return ResponseEntity.ok(response);

    }

    @HasRole({"ADMIN"})
    @DeleteMapping("/deleteState")
    public ResponseEntity<GlobalResponse<Object>> deleteState(@RequestBody StateDTO stateDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.deleteState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("State Deleted Successfully");
        return ResponseEntity.ok(response);
    }

    // 4. Edit State
    @HasRole({"ADMIN"})
    @PutMapping("/editState")
    public ResponseEntity<GlobalResponse<Object>> editStateById(@RequestBody StateDTO stateDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.editState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("State Edited Successfully");
        return ResponseEntity.ok(response);
    }
}
