package com.veeteq.documentmngr.integration.addressbook;

import com.veeteq.documentmngr.config.DocumentProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@Profile("!stub-addressbook")
@EnableConfigurationProperties(AddressBookClientProperties.class)
public class AddressBookClientConfig {
    public final static String ADDRESS_BOOK_HTTP_CLIENT = "addressBookHttpClient";

    @Bean(ADDRESS_BOOK_HTTP_CLIENT)
    RestClient addressBookHttpClient(DocumentProperties properties, AddressBookClientProperties addressBookClientProperties) {
        var requestFactory = getClientHttpRequestFactory(addressBookClientProperties);
        return RestClient.builder()
                .baseUrl(properties.addressbookApiUrl())
                .requestFactory(requestFactory)
                .build();
    }

    private ClientHttpRequestFactory getClientHttpRequestFactory(AddressBookClientProperties addressBookClientProperties) {
        var httpClient = HttpClient.newBuilder().connectTimeout(addressBookClientProperties.connectTimeout()).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(addressBookClientProperties.readTimeout());
        return factory;
    }
}
