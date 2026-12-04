package com.veeteq.documentmngr.integration.addressbook;

import com.veeteq.documentmngr.integration.addressbook.dto.ABContactDto;
import com.veeteq.documentmngr.rest.dto.CounterpartyDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static com.veeteq.documentmngr.integration.addressbook.AddressBookClientConfig.ADDRESS_BOOK_HTTP_CLIENT;

@Service
@Profile("!stub-addressbook")
public class AddressBookRestClient implements AddressBookClient {

    private final RestClient restClient;
    private final AddressBookMapper mapper;

    public AddressBookRestClient(@Qualifier(ADDRESS_BOOK_HTTP_CLIENT) RestClient restClient, AddressBookMapper mapper) {
        this.restClient = restClient;
        this.mapper = mapper;
    }

    @Override
    public Optional<CounterpartyDto> getContact(Long contactId) {
        ABContactDto response;
        try {
            response = restClient.get()
                    .uri("/api/addressbook/contacts/{id}", contactId)
                    .retrieve()
                    .body(ABContactDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new AddressBookUnavailableException(e.getMessage(), e);
        }
        var counterparty = mapper.map(response);
        return Optional.ofNullable(counterparty);
    }

    @Override
    public List<CounterpartyDto> getContacts(Collection<Long> contactIds) {
        return List.of();
    }
}
