package com.veeteq.documentmngr.service.jpa;

import com.veeteq.documentmngr.exception.ConflictException;
import com.veeteq.documentmngr.exception.NotFoundException;
import com.veeteq.documentmngr.mapper.DocumentResponseFactory;
import com.veeteq.documentmngr.model.Document;
import com.veeteq.documentmngr.model.DocumentType;
import com.veeteq.documentmngr.processor.DocumentProcessorFactory;
import com.veeteq.documentmngr.repository.DocumentRepository;
import com.veeteq.documentmngr.rest.dto.DocumentRequestDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import com.veeteq.documentmngr.rest.dto.DocumentsResponseDto;
import com.veeteq.documentmngr.service.DocumentService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

@Service
public class DocumentServiceImpl implements DocumentService {
    private final DocumentProcessorFactory documentProcessorFactory;
    private final DocumentRepository documentRepository;
    private final DocumentResponseFactory documentResponseFactory;

    public DocumentServiceImpl(DocumentProcessorFactory documentProcessorFactory, DocumentRepository documentRepository, DocumentResponseFactory documentResponseFactory) {
        this.documentProcessorFactory = documentProcessorFactory;
        this.documentRepository = documentRepository;
        this.documentResponseFactory = documentResponseFactory;
    }

    @Override
    @Transactional
    public DocumentResponseDto createDocument(DocumentRequestDto documentDto) {
        var documentType = DocumentType.findByValue(documentDto.getDocumentType().getValue());
        var processor = documentProcessorFactory.get(documentType.getProcessorType());
        var document = processor.process(documentDto);
        var savedDocument = documentRepository.save(document);

        return documentResponseFactory.create(savedDocument);
    }

    @Override
    public DocumentResponseDto getDocumentById(Long id) {
        var response = documentRepository.findById(id)
                .map(documentResponseFactory::create)
                .orElseThrow(() -> new NotFoundException("Document not found"));
        return response;
    }

    @Override
    @Transactional
    public DocumentsResponseDto listDocuments(Pageable pageable) {
        var page = documentRepository.findAll(pageable);
        var response = toDocumentsResponseDto(page);
        return response;
    }

    @Override
    @Transactional
    public Optional<DocumentResponseDto> updateDocument(Long id, DocumentRequestDto dto) {

        var result = documentRepository.findById(id)
                .map(document -> {
                    document.clearDocumentItems();

                    // Important: execute orphan removals before reusing sequence numbers
                    documentRepository.flush();

                    var documentType = DocumentType.findByValue(dto.getDocumentType().getValue());
                    var processor = documentProcessorFactory.get(documentType.getProcessorType());

                    var updated = processor.process(document, dto);
                    if (updated != document) throw new IllegalStateException("Document processor returned a different Document instance during update");

                    return documentResponseFactory.create(updated);
                });
        return result;
    }

    @Override
    public Set<String> getMetadata(String property, String pattern, Boolean distinct) {
        Map<String, Function<String, Set<String>>> map = Map.of(
                "documentItemComment", p -> documentRepository.findDistinctComments(p),
                "documentName",        p -> documentRepository.findDistinctNames(p)
        );
        var func = map.get(property);
        if (func == null) throw new IllegalArgumentException("Unsupported document search property: " + property);

        var result = func.apply(pattern);
        return result;
    }

    @Override
    @Transactional
    public DocumentsResponseDto searchDocuments(LocalDate documentDate, Pageable pageable) {
        var page = documentRepository.findByDocumentDate(documentDate, pageable);
        var response = toDocumentsResponseDto(page);
        return response;
    }

    @Override
    @Transactional
    public void deleteById(Long id, int version) {
        var document = documentRepository.findById(id).orElseThrow(() -> new NotFoundException("Document not found"));
        if (!document.getVersion().equals(version)) throw new ConflictException("Conflict", "The entity was already modified in another session");
        documentRepository.delete(document);
    }

    private DocumentsResponseDto toDocumentsResponseDto(Page<Document> page) {
        var dtos = page.getContent().stream()
                .map(documentResponseFactory::create)
                .toList();
        var retVal = new DocumentsResponseDto()
                .data(dtos)
                .currentPage(page.getNumber())
                .pageSize(page.getSize())
                .totalItems(page.getTotalElements())
                .totalPages(page.getTotalPages());
        return retVal;
    }
}
