package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.entity.ReceiptInformation;
import com.upheadmanagment.millmitra.service.ReceiptInformationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/receipt-information")
public class ReceiptInformationController {

    private final ReceiptInformationService service;

    public ReceiptInformationController(ReceiptInformationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReceiptInformation> getAll() {
        return service.getAllReceipts();
    }

    @GetMapping("/{id}")
    public ReceiptInformation getById(@PathVariable Long id) {
        return service.getReceiptById(id).orElseThrow(() -> new RuntimeException("Receipt not found"));
    }

    @PostMapping
    public ReceiptInformation create(@RequestBody ReceiptInformation receiptInformation) {
        return service.createReceipt(receiptInformation);
    }

    @PutMapping("/{id}")
    public ReceiptInformation update(@PathVariable Long id, @RequestBody ReceiptInformation receiptInformation) {
        return service.updateReceipt(id, receiptInformation);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.deleteReceipt(id);
    }
}

