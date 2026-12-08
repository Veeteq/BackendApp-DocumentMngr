package com.veeteq.documentmngr.service.jpa;

import com.veeteq.documentmngr.exception.ConflictException;
import com.veeteq.documentmngr.exception.NotFoundException;
import com.veeteq.documentmngr.mapper.CounterpartyResponseHelper;
import com.veeteq.documentmngr.repository.DocumentRepository;
import com.veeteq.documentmngr.rest.dto.DocumentRequestDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import com.veeteq.documentmngr.rest.dto.DocumentsResponseDto;
import com.veeteq.documentmngr.service.DocumentReaderService;
import com.veeteq.documentmngr.service.DocumentService;
import com.veeteq.documentmngr.service.DocumentWriterService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

@Service
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentReaderService documentReaderService;
    private final DocumentWriterService documentWriterService;
    private final CounterpartyResponseHelper counterpartyResponseHelper;

    public DocumentServiceImpl(DocumentRepository documentRepository, DocumentReaderService documentReaderService, DocumentWriterService documentWriterService, CounterpartyResponseHelper counterpartyResponseHelper) {
        this.documentRepository = documentRepository;
        this.documentReaderService = documentReaderService;
        this.documentWriterService = documentWriterService;
        this.counterpartyResponseHelper = counterpartyResponseHelper;
    }

    @Override
    public DocumentResponseDto createDocument(DocumentRequestDto documentDto) {
        var response = documentWriterService.createDocument(documentDto);
        return response;
    }

    @Override
    public DocumentResponseDto getDocumentById(Long id) {
        var dto = documentReaderService.getById(id);
        counterpartyResponseHelper.enrich(dto);          // no transaction here
        return dto;
    }

    @Override
    public DocumentsResponseDto listDocuments(Pageable pageable) {
        var result = documentReaderService.findAll(pageable);
        counterpartyResponseHelper.enrichAll(result.getData());
        return result;
    }

    @Override
    public Optional<DocumentResponseDto> updateDocument(Long id, DocumentRequestDto dto) {
        var response = documentWriterService.updateDocument(id, dto).map(r -> {
            counterpartyResponseHelper.enrich(r);
            return r;
        });
        return response;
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
    public DocumentsResponseDto searchDocuments(LocalDate documentDate, Pageable pageable) {
        var result = documentReaderService.findByDate(documentDate, pageable);
        counterpartyResponseHelper.enrichAll(result.getData());
        return result;
    }

    @Override
    @Transactional
    public void deleteById(Long id, int version) {
        var document = documentRepository.findById(id).orElseThrow(() -> new NotFoundException("Document not found"));
        if (!document.getVersion().equals(version)) throw new ConflictException("Conflict", "The entity was already modified in another session");
        documentRepository.delete(document);
    }

}
