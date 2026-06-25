package ar.edu.utn.frc.tup.piii.configs;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP-over-WebSocket configuration for real-time battle communication.
 *
 * <ul>
 *     <li>Handshake endpoint: {@code /ws} with SockJS fallback.</li>
 *     <li>Application prefix: {@code /app} — inbound client messages
 *         (e.g. {@code /app/battle/{id}/attack}).</li>
 *     <li>Broker prefixes: {@code /topic} (broadcast) and {@code /queue} (user-specific,
 *         used via {@code /user/queue/...}).</li>
 *     <li>Sessions are authenticated on the STOMP {@code CONNECT} frame by
 *         {@link WebSocketAuthChannelInterceptor}.</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private static final String ALLOWED_ORIGIN = "http://localhost:4200";

    private final WebSocketAuthChannelInterceptor authChannelInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(ALLOWED_ORIGIN)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // In-memory simple broker. /topic for shared broadcasts, /queue for per-user delivery.
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authChannelInterceptor);
    }
}
