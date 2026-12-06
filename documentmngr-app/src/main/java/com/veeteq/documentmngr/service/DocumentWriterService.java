package com.veeteq.documentmngr.service;

import com.veeteq.documentmngr.rest.dto.DocumentRequestDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;

import java.util.Optional;

public interface DocumentWriterService {
    DocumentResponseDto createDocument(DocumentRequestDto documentDto);
    Optional<DocumentResponseDto> updateDocument(Long id, DocumentRequestDto dto);
}
