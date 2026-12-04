package com.veeteq.documentmngr.integration.addressbook;

import com.sun.net.httpserver.HttpServer;
import com.veeteq.documentmngr.config.DocumentProperties;
import com.veeteq.documentmngr.rest.dto.CompanyDto;
import com.veeteq.documentmngr.rest.dto.PersonDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

public class AddressBookRestClientTest {
    private static final String COMPANY_JSON = """
            {"contactType":"COMPANY","id":1,"displayName":"The Plava Laguna Inc.",
             "companyName":"The Plava Laguna Inc.","taxId":"1234-4567-7890",
             "address":{"country":"Poland","postcode":"53-024","city":"Wroclaw","street":"ul. Wietrzna"},
             "tags":["supplier"],"version":0}
            """;

    private static final String PERSON_JSON = """
            {"contactType":"PERSON","id":2,"displayName":"John McClane",
             "firstName":"John","lastName":"McClane",
             "address":{"country":"Poland","postcode":"00-001","city":"Warsaw","street":"ul. Prosta"},
             "tags":[],"version":0}
            """;

    private static final String UNKNOWN_JSON = """
            {"contactType":"ORGANIZATION","id":3,"displayName":"Public Organization",             
             "address":{"country":"Poland","postcode":"00-001","city":"Warsaw","street":"ul. Prosta"},
             "tags":[],"version":0}
            """;

    private MockRestServiceServer server;
    private AddressBookRestClient client;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder().baseUrl("http://addressbook");
        this.server = MockRestServiceServer.bindTo(builder).build();
        this.client = new AddressBookRestClient(builder.build(), new AddressBookMapperImpl());
    }

    @Test
    void getContact_returnsCompany_whenContactExists() {
        expectGetContact(1L).andRespond(withSuccess(COMPANY_JSON, MediaType.APPLICATION_JSON));

        var result = client.getContact(1L);

        assertThat(result).containsInstanceOf(CompanyDto.class);
        var company = (CompanyDto) result.orElseThrow();
        assertThat(company.getType()).isEqualTo(CompanyDto.TypeEnum.COMPANY);
        assertThat(company.getId()).isEqualTo(1L);
        assertThat(company.getDisplayName()).isEqualTo("The Plava Laguna Inc.");
        assertThat(company.getCompanyName()).isEqualTo("The Plava Laguna Inc.");
        assertThat(company.getAddress().getCity()).isEqualTo("Wroclaw");
        server.verify();
    }

    @Test
    void getContact_returnsPerson_whenContactExists() {
        expectGetContact(2L).andRespond(withSuccess(PERSON_JSON, MediaType.APPLICATION_JSON));

        var result = client.getContact(2L);

        assertThat(result).containsInstanceOf(PersonDto.class);
        var person = (PersonDto) result.orElseThrow();
        assertThat(person.getDisplayName()).isEqualTo("John McClane");
        assertThat(person.getFirstName()).isEqualTo("John");
        assertThat(person.getLastName()).isEqualTo("McClane");
        server.verify();
    }

    @Test
    void getContact_returnsEmpty_whenContactNotFound() {
        expectGetContact(3L).andRespond(withStatus(HttpStatus.NOT_FOUND));
        var result = client.getContact(3L);
        assertThat(result).isEmpty();
        server.verify();
    }

    @Test
    void getContact_throwsUnavailable_whenConnectionFails() {
        expectGetContact(4L).andRespond(withException(new IOException("Connection reset")));
        assertThatThrownBy(() -> client.getContact(4L)).isInstanceOf(AddressBookUnavailableException.class);
        server.verify();
    }

    @Test
    void getContact_throwsUnavailable_whenServerReturnsError() {
        expectGetContact(5L).andRespond(withServerError());
        assertThatThrownBy(() -> client.getContact(5L)).isInstanceOf(AddressBookUnavailableException.class);
        server.verify();
    }

    @Test
    void getContact_throwsUnavailable_whenBodyIsMalformed() {
        expectGetContact(6L).andRespond(withSuccess("{bad json}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.getContact(6L)).isInstanceOf(AddressBookUnavailableException.class);
        server.verify();
    }

    @Test
    void getContact_throwsUnavailable_whenContactTypeIsUnknown() {
        expectGetContact(7L).andRespond(withSuccess(UNKNOWN_JSON, MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.getContact(7L)).isInstanceOf(AddressBookUnavailableException.class);
        server.verify();
    }

    @Test
    void getContact_throwsUnavailable_whenAddressBookRespondsTooSlowly() throws Exception {
        var socketAddress = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        var httpServer = HttpServer.create(socketAddress, 0);

        httpServer.createContext("/",  exchange -> {
            try {
                Thread.sleep(2000);
                exchange.sendResponseHeaders(404, -1);
            }  catch (InterruptedException exc) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });

        httpServer.start();
        try {
            var port = httpServer.getAddress().getPort();

            var appProperties = new DocumentProperties(0, 0, "http://localhost:" + port);
            var abClientProperties = new AddressBookClientProperties(Duration.ofMillis(200), Duration.ofMillis(300));
            var restClient = new AddressBookRestClient(new AddressBookClientConfig().addressBookHttpClient(appProperties, abClientProperties), new AddressBookMapperImpl());

            var start = System.nanoTime();
            assertThatThrownBy(() -> restClient.getContact(1L))
                    .isInstanceOf(AddressBookUnavailableException.class)
                    .hasRootCauseInstanceOf(HttpTimeoutException.class);
            var elapsed = System.nanoTime() - start;
            assertThat(Duration.ofNanos(elapsed)).isLessThan(Duration.ofMillis(1500));
        } finally {
            httpServer.stop(0);
        }
    }

    private ResponseActions expectGetContact(long id) {
        return server.expect(requestTo("http://addressbook/api/addressbook/contacts/" + id))
                .andExpect(method(HttpMethod.GET));
    }
}
