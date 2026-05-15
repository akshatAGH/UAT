package com.upheadmanagment.millmitra.controllers.sauda.sales;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.LoadingScheduleDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.sauda.sales.LoadingScheduleService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.V2_BASE_URL + "/loading-schedules")
@RequiredArgsConstructor
public class LoadingScheduleController {

    private final LoadingScheduleService loadingScheduleService;
    private final MassagesUtil massagesUtil;

    @PostMapping
    public ResponseEntity<Object> createSchedule(@RequestBody LoadingScheduleDTO dto) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        loadingScheduleService.createSchedule(dto),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/sauda/{saudaId}")
    public ResponseEntity<Object> getSchedulesBySauda(@PathVariable Long saudaId) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        loadingScheduleService.getSchedulesBySauda(saudaId),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> updateSchedule(@PathVariable Long id, @RequestBody LoadingScheduleDTO dto) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        loadingScheduleService.updateSchedule(id, dto),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteSchedule(@PathVariable Long id) throws EntityNotFoundException {
        loadingScheduleService.deleteSchedule(id);
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        null,
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }
}
