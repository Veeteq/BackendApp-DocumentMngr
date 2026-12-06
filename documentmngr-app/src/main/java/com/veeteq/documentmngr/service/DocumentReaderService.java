package com.veeteq.documentmngr.service;

import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import com.veeteq.documentmngr.rest.dto.DocumentsResponseDto;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface DocumentReaderService {
    DocumentResponseDto getById(Long id);
    DocumentsResponseDto findAll(Pageable pageable);
    DocumentsResponseDto findByDate(LocalDate documentDate, Pageable pageable);
}
