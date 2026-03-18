package dev.mordi.lineuplarry.lineup_larry_backend.shared;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Base support for REST integration tests that use {@link RestTestClient} to
 * call the
 * application and assert common response expectations.
 */
public abstract class RestIntegrationTestSupport {

    @Autowired
    protected RestTestClient client;

    /**
     * Executes a GET request and returns the deserialized response body after
     * asserting a
     * {@code 200 OK} response.
     *
     * @param uri          the URI to send a GET request to
     * @param responseType the expected response body type
     * @param <T>          the deserialized response body type
     * @return the response body
     */
    protected <T> T getOkBody(String uri, ParameterizedTypeReference<T> responseType) {
        return client.get()
                .uri(uri)
                .exchange()
                .expectStatus().isOk()
                .expectBody(responseType)
                .returnResult()
                .getResponseBody();
    }

    /**
     * Executes a GET request and returns the raw response body after asserting the
     * expected
     * status code.
     *
     * @param uri            the URI to send a GET request to
     * @param expectedStatus the expected HTTP status
     * @return the raw response body
     */
    protected String getBody(String uri, HttpStatus expectedStatus) {
        return client.get()
                .uri(uri)
                .exchange()
                .expectStatus().isEqualTo(expectedStatus)
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
    }
}
