package kz.campusride.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Chat request and response bodies.
 */
public final class ChatDtos {

    private ChatDtos() {
    }

    /**
     * Outgoing message.
     *
     * @param text message text, 1-1000 characters
     */
    public record SendMessageRequest(@NotBlank @Size(max = ChatMediator.MAX_LENGTH) String text) {
    }

    /**
     * Message view, also pushed over WebSocket to {@code /user/queue/chat}.
     *
     * @param id         id
     * @param tripId     trip id
     * @param senderId   sender id, null for system messages
     * @param senderName sender name, null for system messages
     * @param content    text or system code
     * @param system     whether this is a system notice
     * @param createdAt  time
     */
    public record ChatMessageResponse(Long id, Long tripId, Long senderId, String senderName, String content,
                                      boolean system, Instant createdAt) {

        static ChatMessageResponse from(ChatMessage m) {
            Long senderId = m.getSender() == null ? null : m.getSender().getId();
            String senderName = m.getSender() == null ? null : m.getSender().getFullName();
            return new ChatMessageResponse(m.getId(), m.getTrip().getId(), senderId, senderName, m.getContent(),
                    m.isSystem(), m.getCreatedAt());
        }
    }
}
