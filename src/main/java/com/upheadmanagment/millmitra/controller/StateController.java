package com.upheadmanagment.millmitra.controller;


import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.StateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/state")
public class StateController {

    @Autowired
    StateService stateService;

    // 1. Get All States
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Object>> getAllStates() throws AppException {
        GlobalResponse<Object> response=new GlobalResponse<>();
        response.setData(stateService.getAllStates());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("State Fetch Successfully");
        return ResponseEntity.ok(response);

    }

    @PostMapping("/createState")
    public ResponseEntity<GlobalResponse<Object>> createState(@RequestBody StateDTO stateDTO) throws AppException {
        GlobalResponse<Object> response=new GlobalResponse<>();
        response.setData(stateService.createState(stateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("State created Successfully");
        return ResponseEntity.ok(response);

    }

    @DeleteMapping("/deleteState")
    public ResponseEntity<GlobalResponse<Object>> deleteState(@RequestBody StateDTO stateDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response=new GlobalResponse<>();
        response.setData(stateService.deleteState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("State Deleted Successfully");
        return ResponseEntity.ok(response);
    }

    // 4. Edit State
    @PutMapping("editState")
    public ResponseEntity<GlobalResponse<Object>> editStateById( @RequestBody StateDTO stateDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response=new GlobalResponse<>();
        response.setData(stateService.editState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("State Edited Successfully");
        return ResponseEntity.ok(response);
    }


}
