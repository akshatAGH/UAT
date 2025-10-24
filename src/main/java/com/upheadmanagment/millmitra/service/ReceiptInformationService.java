package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.entity.ReceiptInformation;
import com.upheadmanagment.millmitra.repository.ReceiptInformationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ReceiptInformationService {

    private final ReceiptInformationRepository repository;

    public ReceiptInformationService(ReceiptInformationRepository repository) {
        this.repository = repository;
    }

    public List<ReceiptInformation> getAllReceipts() {
        return repository.findAll();
    }

    public Optional<ReceiptInformation> getReceiptById(Long id) {
        return repository.findById(id);
    }

    public ReceiptInformation createReceipt(ReceiptInformation receiptInformation) {
        return repository.save(receiptInformation);
    }

    public ReceiptInformation updateReceipt(Long id, ReceiptInformation receiptInformation) {
        receiptInformation.setId(id);
        return repository.save(receiptInformation);
    }

    public void deleteReceipt(Long id) {
        repository.deleteById(id);
    }
}