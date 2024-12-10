package com.upheadmanagment.millmitra.controllers;


import com.upheadmanagment.millmitra.dto.DeliveryDateDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.DeliveryDateService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/DeliveryDate")
@Tag(name = "DeliveryDate APIs")
public class DeliveryDateController {

    @Autowired
    DeliveryDateService deliveryDateService;
    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All DeliveryDate
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Object>> getAllDeliveryDate(@RequestParam(defaultValue = "0",required = false) int page,
                                                                     @RequestParam(defaultValue = "10",required = false) int size) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.getAllDeliveryDate(page, size));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);

    }

    @PostMapping("/createDeliveryDate")
    public ResponseEntity<Object> createDeliveryDate(@RequestBody DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.createDeliveryDate(deliveryDateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);

    }

    @DeleteMapping("/deleteDeliveryDate")
    public ResponseEntity<Object> deleteDeliveryDate(@RequestBody DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.deleteDeliveryDate(deliveryDateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/editDeliveryDate")
    public ResponseEntity<Object> editDeliveryDateById(@RequestBody DeliveryDateDTO deliveryDateDTO) throws AppException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.updateDeliveryDate(deliveryDateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
