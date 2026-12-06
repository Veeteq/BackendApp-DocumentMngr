package com.veeteq.documentmngr.service.jpa;

import com.veeteq.documentmngr.mapper.DocumentMapper;
import com.veeteq.documentmngr.model.DocumentType;
import com.veeteq.documentmngr.processor.DocumentProcessorFactory;
import com.veeteq.documentmngr.repository.DocumentRepository;
import com.veeteq.documentmngr.rest.dto.DocumentRequestDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import com.veeteq.documentmngr.service.DocumentWriterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class DocumentWriterServiceImpl implements DocumentWriterService {

    private final DocumentProcessorFactory documentProcessorFactory;
    private final DocumentRepository documentRepository;
    private final DocumentMapper documentMapper;

    public DocumentWriterServiceImpl(DocumentProcessorFactory documentProcessorFactory, DocumentRepository documentRepository, DocumentMapper documentMapper) {
        this.documentProcessorFactory = documentProcessorFactory;
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
    }

    @Override
    @Transactional
    public DocumentResponseDto createDocument(DocumentRequestDto documentDto) {
        var documentType = DocumentType.findByValue(documentDto.getDocumentType().getValue());
        var processor = documentProcessorFactory.get(documentType.getProcessorType());
        var document = processor.process(documentDto);
        var savedDocument = documentRepository.save(document);
        var response = documentMapper.toDto(savedDocument);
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

                    return documentMapper.toDto(updated);
                });
        return result;
    }
}
