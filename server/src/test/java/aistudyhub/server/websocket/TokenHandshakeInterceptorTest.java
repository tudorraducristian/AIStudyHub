package aistudyhub.server.websocket;

import aistudyhub.server.auth.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.socket.WebSocketHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenHandshakeInterceptorTest {
    TokenService tokens = mock(TokenService.class);
    TokenHandshakeInterceptor interceptor = new TokenHandshakeInterceptor(tokens);
    WebSocketHandler handler = mock(WebSocketHandler.class);

    @Test void validTokenPutsUserIdInAttributes() throws Exception {
        when(tokens.findUserId("abc")).thenReturn(Optional.of(5L));
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();
        Map<String, Object> attributes = new HashMap<>();

        boolean accepted = interceptor.beforeHandshake(request("token=abc"),
                new ServletServerHttpResponse(servletResponse), handler, attributes);

        assertThat(accepted).isTrue();
        assertThat(attributes.get("userId")).isEqualTo(5L);
    }

    @Test void missingOrInvalidTokenIsRejectedWith401() throws Exception {
        when(tokens.findUserId("rau")).thenReturn(Optional.empty());
        for (String query : new String[] {null, "token=rau"}) {
            MockHttpServletResponse servletResponse = new MockHttpServletResponse();
            Map<String, Object> attributes = new HashMap<>();

            boolean accepted = interceptor.beforeHandshake(request(query),
                    new ServletServerHttpResponse(servletResponse), handler, attributes);

            assertThat(accepted).as("query %s", query).isFalse();
            assertThat(servletResponse.getStatus()).as("query %s", query).isEqualTo(401);
            assertThat(attributes).doesNotContainKey("userId");
        }
    }

    private static ServletServerHttpRequest request(String queryString) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/ws");
        request.setQueryString(queryString);
        return new ServletServerHttpRequest(request);
    }
}
