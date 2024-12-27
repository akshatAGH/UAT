package com.upheadmanagment.millmitra.controllers;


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

import java.util.Map;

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
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllUnloadingReports(@RequestParam(defaultValue = "0", required = false) int page,
                                                                                      @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        Map<String, Object> reportsResponse = unloadingReportService.getUnloadingReports(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(reportsResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);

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
    public ResponseEntity<GlobalResponse<Object>> deleteUnloadingReport(@RequestBody UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.deleteUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // 4. Edit Unloading Report
    @PutMapping("/editUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> editUnloadingReportById(@RequestBody UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.updateUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
