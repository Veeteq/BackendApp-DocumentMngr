package com.veeteq.documentmngr.mapper;

import com.veeteq.documentmngr.integration.addressbook.AddressBookClient;
import com.veeteq.documentmngr.integration.addressbook.AddressBookUnavailableException;
import com.veeteq.documentmngr.rest.dto.CompanyDto;
import com.veeteq.documentmngr.rest.dto.CounterpartyDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CounterpartyResponseHelperTest {

    @Mock
    private AddressBookClient addressBookClient;

    private CounterpartyResponseHelper responseHelper;

    @BeforeEach
    void setUp() {
        responseHelper = new CounterpartyResponseHelper(addressBookClient);
    }

    @Test
    void shouldFetchEachDistinctCounterpartyOnlyOnce() {
        var company1 = createCompanyDto(1);
        var company2 = createCompanyDto(2);
        when(addressBookClient.getContact(1L)).thenReturn(Optional.of(company1));
        when(addressBookClient.getContact(2L)).thenReturn(Optional.of(company2));
        var docs = List.of(createDocumentResponseDto(10, 1L),
                           createDocumentResponseDto(11, 1L),
                           createDocumentResponseDto(12, 2L));

        responseHelper.enrichAll(docs);

        verify(addressBookClient, times(1)).getContact(1L);
        verify(addressBookClient, times(1)).getContact(2L);
        verifyNoMoreInteractions(addressBookClient);
        assertThat(docs.get(0).getCounterparty()).isSameAs(company1);
        assertThat(docs.get(1).getCounterparty()).isSameAs(company1);
        assertThat(docs.get(2).getCounterparty()).isSameAs(company2);
    }

    @Test
    void shouldNotCallAddressBookForDocumentsWithoutCounterparty() {
        var docs = List.of(createDocumentResponseDto(10, null));

        responseHelper.enrichAll(docs);

        verifyNoInteractions(addressBookClient);
        assertThat(docs.get(0).getCounterparty()).isNull();
    }

    @Test
    void shouldContinueAfterContactWasNotFound() {
        var company2 = createCompanyDto(2);
        when(addressBookClient.getContact(1L)).thenReturn(Optional.empty());
        when(addressBookClient.getContact(2L)).thenReturn(Optional.of(company2));
        var docs = List.of(createDocumentResponseDto(10, 1L),
                           createDocumentResponseDto(11, 2L));

        responseHelper.enrichAll(docs);

        assertThat(docs.get(0).getCounterparty()).isNull();
        assertThat(docs.get(1).getCounterparty()).isSameAs(company2);
    }

    @Test
    void shouldStopCallingAddressBookAfterFirstFailure() {
        when(addressBookClient.getContact(1L))
                .thenThrow(new AddressBookUnavailableException("down", new IOException()));
        var docs = List.of(createDocumentResponseDto(10, 1L),
                createDocumentResponseDto(11, 2L),
                createDocumentResponseDto(12, 3L));

        assertThatCode(() -> responseHelper.enrichAll(docs)).doesNotThrowAnyException();

        verify(addressBookClient).getContact(1L);
        verifyNoMoreInteractions(addressBookClient);          // 2 and 3 were never asked for
        assertThat(docs).allSatisfy(d -> assertThat(d.getCounterparty()).isNull());
    }

    @Test
    void shouldKeepResultsFetchedBeforeFailure() {
        var company1 = createCompanyDto(1);
        when(addressBookClient.getContact(1L)).thenReturn(Optional.of(company1));
        when(addressBookClient.getContact(2L))
                .thenThrow(new AddressBookUnavailableException("down", new IOException()));
        var docs = List.of(createDocumentResponseDto(10, 1L),
                createDocumentResponseDto(11, 2L),
                createDocumentResponseDto(12, 3L));

        responseHelper.enrichAll(docs);

        assertThat(docs.get(0).getCounterparty()).isSameAs(company1);
        assertThat(docs.get(1).getCounterparty()).isNull();
        assertThat(docs.get(2).getCounterparty()).isNull();
        verify(addressBookClient, never()).getContact(3L);
    }

    @Test
    void enrichShouldBehaveLikeEnrichAllForSingleDocument() {
        var company1 = createCompanyDto(1);
        when(addressBookClient.getContact(1L)).thenReturn(Optional.of(company1));
        var document = createDocumentResponseDto(10, 1L);

        responseHelper.enrich(document);

        assertThat(document.getCounterparty()).isSameAs(company1);
    }

    private static CounterpartyDto createCompanyDto(long id) {
        return new CompanyDto().id(id).displayName("Company " + id);
    }

    private static DocumentResponseDto createDocumentResponseDto(long documentId, Long counterpartyId) {
        return new DocumentResponseDto().documentId(documentId).counterpartyId(counterpartyId);
    }
}
