package com.veeteq.documentmngr.integration.addressbook;

import com.veeteq.documentmngr.rest.dto.CounterpartyDto;

import java.util.Optional;

public interface AddressBookClient {
    Optional<CounterpartyDto> getContact(Long contactId);
}