package com.veeteq.documentmngr.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.veeteq.documentmngr.config.TestSecurityProblemSupportConfig;
import com.veeteq.documentmngr.exception.ExceptionHandling;
import com.veeteq.documentmngr.rest.api.DocumentController;
import com.veeteq.documentmngr.rest.dto.*;
import com.veeteq.documentmngr.service.DocumentService;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.veeteq.documentmngr.config.ApiConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DocumentController.class)
@Import({SecurityConfig.class,
         ExceptionHandling.class,
         TestSecurityProblemSupportConfig.class})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class DocumentSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @Order(value = 0)
    @DisplayName("Test Security - Should Reject Create Document Request Without Token")
    void shouldRejectCreateDocumentWithoutToken() throws Exception {
        var transactionId = UUID.randomUUID().toString();
        mockMvc.perform(post(DOCUMENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(value = 1)
    @DisplayName("Test Security - Should Allow Create Document Request With Valid Token")
    void shouldAllowCreateDocumentWithValidToken() throws Exception {
        var transactionId = UUID.randomUUID().toString();

        var jwt = jwtWithRoles("valid-token", List.of("DOCUMENT_ADMIN"));
        when(jwtDecoder.decode("valid-token")).thenReturn(jwt);

        var request = createSampleRequest();
        var response = createSampleResponse();
        when(documentService.createDocument(any(DocumentRequestDto.class))).thenReturn(response);

        mockMvc.perform(post(DOCUMENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(AUTHORIZATION, "Bearer valid-token")
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(header().exists(LOCATION))
                .andExpect(header().exists(TRANSACTION_ID))
                .andExpect(header().string(TRANSACTION_ID, transactionId));

        verify(documentService).createDocument(any(DocumentRequestDto.class));
    }

    @Test
    @Order(value = 2)
    @DisplayName("Test Security - Should Reject Create Document Request With Invalid Token")
    void shouldRejectCreateDocumentWithInvalidToken() throws Exception {
        var transactionId = UUID.randomUUID().toString();

        when(jwtDecoder.decode("invalid-token")).thenThrow(new BadJwtException("Invalid token"));

        mockMvc.perform(post(DOCUMENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(AUTHORIZATION, "Bearer invalid-token")
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(value = 3)
    @DisplayName("Test Security - Should Reject Create Document Request Without Document Admin Role")
    void shouldRejectCreateDocumentWithoutDocumentAdminRole() throws Exception {
        var transactionId = UUID.randomUUID().toString();

        var jwt = jwtWithRoles("account-admin-token", List.of("ACCOUNT_ADMIN"));
        when(jwtDecoder.decode("account-admin-token")).thenReturn(jwt);

        mockMvc.perform(post(DOCUMENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(AUTHORIZATION, "Bearer account-admin-token")
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(value = 4)
    @DisplayName("Test Security - Should Reject Delete Document Request Without Token")
    void shouldRejectDeleteDocumentWithoutToken() throws Exception {
        var documentId = 7501L;
        var version = 0;

        var transactionId = UUID.randomUUID().toString();
        mockMvc.perform(delete(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .param("version", String.valueOf(version))
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId))
                .andDo(print())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(documentService);
    }

    @Test
    @Order(value = 5)
    @DisplayName("Test Security - Should Reject Delete Document Request Without Document Admin Role")
    void shouldRejectDeleteDocumentWithoutDocumentAdminRole() throws Exception {
        var documentId = 7502L;
        var version = 0;

        var transactionId = UUID.randomUUID().toString();

        var jwt = jwtWithRoles("account-admin-token", List.of("ACCOUNT_ADMIN"));
        when(jwtDecoder.decode("account-admin-token")).thenReturn(jwt);

        mockMvc.perform(delete(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .param("version", String.valueOf(version))
                        .header(AUTHORIZATION, "Bearer account-admin-token")
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId))
                .andDo(print())
                .andExpect(status().isForbidden());

        verifyNoInteractions(documentService);
    }

    @Test
    @Order(value = 6)
    @DisplayName("Test Security - Should Allow Delete Document Request With Document Admin Role")
    void shouldAllowDeleteDocumentWithDocumentAdminRole() throws Exception {
        var documentId = 7503L;
        var version = 0;

        var transactionId = UUID.randomUUID().toString();

        var jwt = jwtWithRoles("document-admin-token", List.of("DOCUMENT_ADMIN"));
        when(jwtDecoder.decode("document-admin-token")).thenReturn(jwt);

        mockMvc.perform(delete(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .param("version", String.valueOf(version))
                        .header(AUTHORIZATION, "Bearer document-admin-token")
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId))
                .andDo(print())
                .andExpect(status().isNoContent());

        verify(documentService).deleteById(documentId, version);
    }

    @Test
    @Order(value = 7)
    @DisplayName("Test Security - Should Reject PUT Document Request Without Token")
    void shouldRejectUpdateDocumentWithoutToken() throws Exception {
        var documentId = 7601L;
        var transactionId = UUID.randomUUID().toString();

        mockMvc.perform(put(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content(objectMapper.writeValueAsString(createSampleRequest())))
                .andDo(print())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(documentService);
    }

    @Test
    @Order(value = 8)
    @DisplayName("Test Security - Should Reject PUT Document Request Without Document Admin Role")
    void shouldRejectUpdateDocumentWithoutDocumentAdminRole() throws Exception {
        var documentId = 7602L;
        var transactionId = UUID.randomUUID().toString();
        var token = "account-admin-token";
        when(jwtDecoder.decode(token)).thenReturn(jwtWithRoles(token, List.of("ACCOUNT_ADMIN")));

        mockMvc.perform(put(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(AUTHORIZATION, "Bearer " + token)
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content(objectMapper.writeValueAsString(createSampleRequest())))
                .andDo(print())
                .andExpect(status().isForbidden());

        verifyNoInteractions(documentService);
    }

    @Test
    @Order(value = 9)
    @DisplayName("Test Security - Should Allow PUT Document Request With Document Admin Role")
    void shouldAllowUpdateDocumentWithDocumentAdminRole() throws Exception {
        var documentId = 7603L;
        var transactionId = UUID.randomUUID().toString();
        var token = "document-admin-token";
        when(jwtDecoder.decode(token)).thenReturn(jwtWithRoles(token, List.of("DOCUMENT_ADMIN")));
        when(documentService.updateDocument(eq(documentId), any(DocumentRequestDto.class)))
                .thenReturn(Optional.of(createSampleResponse()));

        mockMvc.perform(put(DOCUMENTS_URL.concat("/{documentId}"), documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(AUTHORIZATION, "Bearer " + token)
                        .header(ACCEPT_LANGUAGE_HEADER, ACCEPT_LANGUAGE)
                        .header(TRANSACTION_ID, transactionId)
                        .content(objectMapper.writeValueAsString(createSampleRequest())))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(header().string(TRANSACTION_ID, transactionId))
                .andExpect(jsonPath("$.documentId").value(12345));

        var captor = ArgumentCaptor.forClass(DocumentRequestDto.class);
        verify(documentService).updateDocument(eq(documentId), captor.capture());
        assertThat(captor.getValue().getAccountId()).isEqualTo(67890L);
    }

    private DocumentRequestDto createSampleRequest() {
        var paymentDto = new PaymentDto()
                .paymentMethod("Credit Card")
                .exchangeRate(BigDecimal.ONE);

        var documentItemRequestDto = new DocumentItemRequestDto()
                .itemType(DocumentItemTypeDto.EXP)
                .itemId(98765L)
                .itemQuantity(new BigDecimal("10.5"))
                .itemPrice(new BigDecimal("99.99"));

        return new DocumentRequestDto()
                .documentDate(LocalDate.parse("2023-10-01"))
                .documentType(DocumentTypeDto.INVOICE)
                .documentName("October Invoice")
                .accountId(67890L)
                .payment(paymentDto)
                .documentItems(List.of(documentItemRequestDto));
    }

    private DocumentResponseDto createSampleResponse() {
        return new DocumentResponseDto()
                .documentId(12345L)
                .documentName("October Invoice")
                .documentDate(LocalDate.parse("2023-10-01"))
                .documentType("Invoice")
                .documentAmount(new BigDecimal("11.90"));
    }

    private Jwt jwtWithRoles(String tokenValue, Collection<String> roles) {
        var jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("jmclane")
                .claim("roles", roles)
                .issuer("http://localhost:8282")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        return jwt;
    }
}
