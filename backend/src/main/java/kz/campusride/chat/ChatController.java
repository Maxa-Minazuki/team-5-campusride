package kz.campusride.chat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import kz.campusride.chat.ChatDtos.ChatMessageResponse;
import kz.campusride.chat.ChatDtos.SendMessageRequest;
import kz.campusride.common.ApiException;
import kz.campusride.common.PageResponse;
import kz.campusride.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trip chat over REST and STOMP. Both channels go through the same mediator.
 */
@RestController
@RequestMapping("/api/v1/trips/{tripId}/messages")
@Tag(name = "Chat", description = "Trip chat (REST + STOMP /app/trips/{tripId}/chat)")
public class ChatController {

    private final ChatMediator mediator;

    public ChatController(ChatMediator mediator) {
        this.mediator = mediator;
    }

    @GetMapping
    @Operation(summary = "Chat history, newest first (participants only)")
    public PageResponse<ChatMessageResponse> history(@AuthenticationPrincipal AuthUser user,
                                                     @PathVariable Long tripId,
                                                     @ParameterObject Pageable pageable) {
        return mediator.history(tripId, user.id(), pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Send a message (participants only, while the trip is active)")
    public ChatMessageResponse send(@AuthenticationPrincipal AuthUser user, @PathVariable Long tripId,
                                    @Valid @RequestBody SendMessageRequest request) {
        return mediator.send(tripId, user.id(), request.text());
    }

    /**
     * STOMP entry point; the stored message is delivered to members through the mediator.
     *
     * @param tripId    trip room
     * @param request   message
     * @param principal authenticated WebSocket user
     */
    @MessageMapping("/trips/{tripId}/chat")
    public void sendOverWebSocket(@DestinationVariable Long tripId, @Payload SendMessageRequest request,
                                  Principal principal) {
        mediator.send(tripId, Long.valueOf(principal.getName()), request.text());
    }

    @MessageExceptionHandler(ApiException.class)
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public String handleWebSocketError(ApiException ex) {
        return ex.getCode();
    }
}
