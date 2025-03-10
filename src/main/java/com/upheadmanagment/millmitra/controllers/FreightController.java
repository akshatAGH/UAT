package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.FreightDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.FreightService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/freight")
@Tag(name = "Freight APIs")
public class FreightController {

    @Autowired
    private FreightService freightService;

    @Autowired
    private MassagesUtil massagesUtil;

    // Get Freight with Pagination
    @GetMapping("/get")
    public ResponseEntity<Object> getFreight() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(freightService.getFreight());
        return ResponseEntity.ok(response);
    }

    // Get Freight with Pagination
    @GetMapping("/get-formatted")
    public ResponseEntity<Object> getFreightFormat() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(freightService.getFreightWithFormat(true));
        return ResponseEntity.ok(response);
    }

    // Create Freight
    @PostMapping("/create")
    public ResponseEntity<Object> createFreight(@RequestBody @Valid FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(freightService.createFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // Update Freight
    @PutMapping("/update")
    public ResponseEntity<Object> updateFreight(@RequestBody FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.updateFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update-all")
    public ResponseEntity<Object> updateBulkFreight(@RequestBody List<FreightDTO> freightDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.bulkUpdateFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    // Delete Freight
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteFreight(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.deleteFreight(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
