package com.upheadmanagment.millmitra.service.features.broker_app.document;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.document.DocumentRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.document.DocumentResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.document.Document;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.features.broker_app.document.DocumentRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * DocumentService - Service interface for document operations.
 *
 * @author AKSHAT GARG
 * @since 06-01-26
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentService extends BrokerAppBaseService {

    private final DocumentRepo documentRepo;

    @Transactional
    public DocumentResponse createDocument(DocumentRequest request) {
        Document document = modelMapper.map(request, Document.class);
        documentRepo.save(document);
        return mapToDTO(document);
    }

    @Transactional
    public DocumentResponse updateDocument(DocumentRequest request) throws EntityNotFoundException {
        Document existingDocument = documentRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));

        PartialUpdateUtil.updateIfNotNull(request.getName(), existingDocument::setName);
        PartialUpdateUtil.updateIfNotNull(request.getUrl(), existingDocument::setUrl);
        Document updatedDocument = documentRepo.save(existingDocument);
        return mapToDTO(updatedDocument);
    }

    public List<DocumentResponse> getAllDocuments() {
        List<Document> documents = documentRepo.findAllByDeletedFalse();
        return documents.stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Transactional
    public DocumentResponse deleteDocument(Long documentId) throws EntityNotFoundException {
        Document existingDocument = documentRepo.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));

        existingDocument.setDeleted(true);
        documentRepo.save(existingDocument);
        return mapToDTO(existingDocument);
    }

}