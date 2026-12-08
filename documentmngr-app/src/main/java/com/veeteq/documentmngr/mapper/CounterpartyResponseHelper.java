package com.veeteq.documentmngr.mapper;

import com.veeteq.documentmngr.integration.addressbook.AddressBookClient;
import com.veeteq.documentmngr.integration.addressbook.AddressBookUnavailableException;
import com.veeteq.documentmngr.rest.dto.CounterpartyDto;
import com.veeteq.documentmngr.rest.dto.DocumentResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

@Service
public class CounterpartyResponseHelper {
    private final static Logger LOGGER = LoggerFactory.getLogger(CounterpartyResponseHelper.class);

    private final AddressBookClient addressBookClient;

    public CounterpartyResponseHelper(AddressBookClient addressBookClient) {
        this.addressBookClient = addressBookClient;
    }

    public void enrich(DocumentResponseDto dto) {
        if (dto.getCounterpartyId() == null) return;
        enrichAll(List.of(dto));
    }

    public void enrichAll(List<DocumentResponseDto> dtos) {
        var contacts = new HashMap<Long, Optional<CounterpartyDto>>();   // id -> result (also "not found")
        var unavailable = false;
        var skipped = 0;
        Long firstFailedId = null;
        String firstFailure = null;

        for (var dto : dtos) {
            var id = dto.getCounterpartyId();
            if (id == null) continue;

            if (!contacts.containsKey(id)) {
                if (unavailable) {
                    skipped++;
                    continue;
                }
                try {
                    var result = addressBookClient.getContact(id);
                    contacts.put(id, result);
                } catch (AddressBookUnavailableException exc) {
                    unavailable = true;
                    skipped++;
                    firstFailedId = id;
                    firstFailure = exc.getMessage();
                    continue;
                }
            }
            contacts.get(id).ifPresent(dto::setCounterparty);
        }
        if (skipped > 0) {
            LOGGER.warn("Address book unavailable (first failure: counterparty {}: {}); counterparty data skipped for {} document(s)",
                    firstFailedId, firstFailure, skipped);
        }
    }
}
