package kz.campusride.security;

import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP sessions with the same JWT as the REST API and restricts what a
 * client may do: subscribe only to its own {@code /user/queue/**} and send only to
 * {@code /app/**}. Nobody can subscribe to another user's chat or notifications.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String USER_QUEUE_PREFIX = "/user/queue/";
    private static final String APP_PREFIX = "/app/";

    private final TokenAuthenticator tokenAuthenticator;

    public StompAuthInterceptor(TokenAuthenticator tokenAuthenticator) {
        this.tokenAuthenticator = tokenAuthenticator;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
            accessor.setUser(tokenAuthenticator.authenticate(header)
                    .orElseThrow(() -> new MessageDeliveryException("UNAUTHORIZED")));
        } else if (command == StompCommand.SUBSCRIBE) {
            requireUser(accessor);
            requirePrefix(accessor.getDestination(), USER_QUEUE_PREFIX);
        } else if (command == StompCommand.SEND) {
            requireUser(accessor);
            requirePrefix(accessor.getDestination(), APP_PREFIX);
        }
        return message;
    }

    private static void requireUser(StompHeaderAccessor accessor) {
        if (accessor.getUser() == null) {
            throw new MessageDeliveryException("UNAUTHORIZED");
        }
    }

    private static void requirePrefix(String destination, String prefix) {
        if (destination == null || !destination.startsWith(prefix)) {
            throw new MessageDeliveryException("FORBIDDEN_DESTINATION");
        }
    }
}
