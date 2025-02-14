package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.RequisitionIdParameterDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.RequisitionIdParameterService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/requisitionIdParameter")
@Tag(name = "Requisition ID Parameter APIs")
public class RequisitionIdParameterController {

    @Autowired
    private RequisitionIdParameterService requisitionIdParameterService;

    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<Object> createRequisitionIdParameter(@RequestBody @Valid RequisitionIdParameterDTO requisitionIdParameterDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(requisitionIdParameterService.createRequisitionIdParameter(requisitionIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllRequisitionIdParameters() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(requisitionIdParameterService.getAllRequisitionIdParameters());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateRequisitionIdParameter(@RequestBody @Valid RequisitionIdParameterDTO requisitionIdParameterDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(requisitionIdParameterService.updateRequisitionIdParameter(requisitionIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteRequisitionIdParameter(@Valid @RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        requisitionIdParameterService.deleteRequisitionIdParameter(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
