package com.veeteq.documentmngr.integration.addressbook;

public class AddressBookUnavailableException extends RuntimeException {

    public AddressBookUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
