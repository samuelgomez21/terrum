package com.terrum.auth.rate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    @Test
    void shouldUseRemoteAddrByDefaultEvenWithForwardedHeaders() {
        ClientIpResolver resolver = new ClientIpResolver(false);
        MockHttpServletRequest request = requestWithProxyHeaders();

        assertThat(resolver.resolve(request)).isEqualTo("10.10.10.10");
    }

    @Test
    void shouldUseFirstForwardedForWhenForwardedHeadersAreTrusted() {
        ClientIpResolver resolver = new ClientIpResolver(true);
        MockHttpServletRequest request = requestWithProxyHeaders();

        assertThat(resolver.resolve(request)).isEqualTo("1.2.3.4");
    }

    @Test
    void shouldUseRealIpWhenTrustedAndForwardedForIsMissing() {
        ClientIpResolver resolver = new ClientIpResolver(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.10.10.10");
        request.addHeader("X-Real-IP", "5.6.7.8");

        assertThat(resolver.resolve(request)).isEqualTo("5.6.7.8");
    }

    private MockHttpServletRequest requestWithProxyHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.10.10.10");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 9.9.9.9");
        request.addHeader("X-Real-IP", "5.6.7.8");
        return request;
    }
}
