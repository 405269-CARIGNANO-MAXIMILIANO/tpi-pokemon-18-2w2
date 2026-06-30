package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.security.UserDetailsServiceImpl;
import ar.edu.utn.frc.tup.piii.utils.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthChannelInterceptorTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private UserDetailsServiceImpl userDetailsService;

    @Mock
    private MessageChannel channel;

    @InjectMocks
    private WebSocketAuthChannelInterceptor interceptor;

    private Message<?> buildConnectMessage(String authHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authHeader != null) {
            accessor.addNativeHeader("Authorization", authHeader);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<?> buildNonConnectMessage(StompCommand command) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void preSend_connectWithValidToken_setsUser() {
        String token = "valid.token";
        String username = "ash";
        UserDetails userDetails = User.withUsername(username)
                .password("hash")
                .roles("PLAYER")
                .build();

        when(jwtUtil.extractUsername(token)).thenReturn(username);
        when(userDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(jwtUtil.isTokenValid(token, userDetails)).thenReturn(true);

        Message<?> message = buildConnectMessage("Bearer " + token);
        Message<?> result = interceptor.preSend(message, channel);

        assertThat(result).isNotNull();
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
        assertThat(resultAccessor.getUser()).isNotNull();
        assertThat(resultAccessor.getUser().getName()).isEqualTo(username);
    }

    @Test
    void preSend_connectWithInvalidToken_throwsMessagingException() {
        String token = "expired.token";
        String username = "ash";
        UserDetails userDetails = User.withUsername(username)
                .password("hash")
                .roles("PLAYER")
                .build();

        when(jwtUtil.extractUsername(token)).thenReturn(username);
        when(userDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(jwtUtil.isTokenValid(token, userDetails)).thenReturn(false);

        Message<?> message = buildConnectMessage("Bearer " + token);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("Invalid or expired JWT");
    }

    @Test
    void preSend_connectWithMissingAuthHeader_throwsMessagingException() {
        Message<?> message = buildConnectMessage(null);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("Missing or malformed Authorization header");

        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void preSend_connectWithNonBearerHeader_throwsMessagingException() {
        Message<?> message = buildConnectMessage("Basic dXNlcjpwYXNz");

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("Missing or malformed Authorization header");

        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void preSend_nonConnectCommand_passesThrough() {
        Message<?> message = buildNonConnectMessage(StompCommand.SEND);
        Message<?> result = interceptor.preSend(message, channel);

        assertThat(result).isSameAs(message);
        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void preSend_subscribeCommand_passesThrough() {
        Message<?> message = buildNonConnectMessage(StompCommand.SUBSCRIBE);
        Message<?> result = interceptor.preSend(message, channel);

        assertThat(result).isSameAs(message);
        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void preSend_connectWithJwtExtractionException_throwsWrappedMessagingException() {
        String token = "bad.token";

        when(jwtUtil.extractUsername(token)).thenThrow(new RuntimeException("parse error"));

        Message<?> message = buildConnectMessage("Bearer " + token);

        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("STOMP authentication failed");
    }
}
