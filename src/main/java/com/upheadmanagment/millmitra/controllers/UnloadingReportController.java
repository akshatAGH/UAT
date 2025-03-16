package com.upheadmanagment.millmitra.controllers;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.UnloadingReportDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.UnloadingReportService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/UnloadingReport")
@Tag(name = "UnloadingReport APIs")
public class UnloadingReportController {

    @Autowired
    UnloadingReportService unloadingReportService;
    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All Unloading Reports
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllUnloadingReports(@RequestParam(defaultValue = "0", required = false) int page,
                                                         @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(unloadingReportService.getUnloadingReports(page, size));
        return ResponseEntity.ok(response);
    }


    @PostMapping("/createUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> createUnloadingReport(@RequestBody UnloadingReportDTO unloadingReportDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.createUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    @DeleteMapping("/deleteUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> deleteUnloadingReport(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.deleteUnloadingReport(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // 4. Edit Unloading Report
    @PutMapping("/editUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> editUnloadingReportById(@RequestBody UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.updateUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
