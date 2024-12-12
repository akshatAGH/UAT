package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.MillService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/Mill")
@Tag(name = "Mill APIs")
public class MillController {

    @Autowired
    MillService millService;
    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All Mill
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllMill(@RequestParam(defaultValue = "0", required = false) int page,
                                                                            @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        Map<String, Object> millsResponse = millService.getMill(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(millsResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);

    }

    @PostMapping("/createMill")
    public ResponseEntity<GlobalResponse<Object>> createMill(@RequestBody MillDTO millDTO) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.createMill(millDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);

    }

    @DeleteMapping("/deleteMill")
    public ResponseEntity<GlobalResponse<Object>> deleteMill(@RequestBody MillDTO millDTO) throws EntityNotFoundException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.deleteMill(millDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    // 4. Edit State
    @PutMapping("/editMill")
    public ResponseEntity<GlobalResponse<Object>> editMillById(@RequestBody MillDTO millDTO) throws EntityNotFoundException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.updateMill(millDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
