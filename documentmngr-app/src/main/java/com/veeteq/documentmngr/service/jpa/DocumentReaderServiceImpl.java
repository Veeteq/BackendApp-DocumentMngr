package com.veeteq.documentmngr.service.jpa;

import com.veeteq.documentmngr.exception.NotFoundException;
import com.veeteq.documentmngr.mapper.DocumentMapper;
import com.veeteq.documentmngr.model.Document;
import com.veeteq.documentmngr.repository.DocumentRepository;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import com.veeteq.documentmngr.rest.dto.DocumentsResponseDto;
import com.veeteq.documentmngr.service.DocumentReaderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class DocumentReaderServiceImpl implements DocumentReaderService {

    private final DocumentRepository documentRepository;
    private final DocumentMapper documentMapper;

    public DocumentReaderServiceImpl(DocumentRepository documentRepository, DocumentMapper documentMapper) {
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
    }

    @Override
    public DocumentResponseDto getById(Long id) {
        var response = documentRepository.findById(id)
                .map(documentMapper::toDto)
                .orElseThrow(() -> new NotFoundException("Document not found"));
        return response;
    }

    @Override
    public DocumentsResponseDto findAll(Pageable pageable) {
        var page = documentRepository.findAll(pageable);
        var response = toDocumentsResponseDto(page);
        return response;
    }

    @Override
    public DocumentsResponseDto findByDate(LocalDate documentDate, Pageable pageable) {
        var page = documentRepository.findByDocumentDate(documentDate, pageable);
        var response = toDocumentsResponseDto(page);
        return response;
    }

    private DocumentsResponseDto toDocumentsResponseDto(Page<Document> page) {
        var dtos = page.getContent().stream()
                .map(documentMapper::toDto)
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
