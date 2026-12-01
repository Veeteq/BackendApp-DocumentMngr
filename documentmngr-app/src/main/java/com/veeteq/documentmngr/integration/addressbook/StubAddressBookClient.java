package com.veeteq.documentmngr.integration.addressbook;

import com.veeteq.documentmngr.rest.dto.CompanyDto;
import com.veeteq.documentmngr.rest.dto.CounterpartyDto;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Profile("stub-addressbook")
public class StubAddressBookClient implements AddressBookClient {

    private final Map<Long, CounterpartyDto> contacts;

    public StubAddressBookClient() {
        this.contacts = Map.of(
                1L, createCounterparty(1L, "Test Counterparty 1"),
                2L, createCounterparty(2L, "Test Counterparty 2"),
                3L, createCounterparty(3L, "Test Counterparty 3")
        );
    }

    @Override
    public Optional<CounterpartyDto> getContact(Long contactId) {
        return Optional.ofNullable(contacts.get(contactId));
    }

    @Override
    public List<CounterpartyDto> getContacts(Collection<Long> contactIds) {
        return List.of();
    }

    private CounterpartyDto createCounterparty(long id, String name) {
        return new CompanyDto().id(id).displayName(name);
    }
}
