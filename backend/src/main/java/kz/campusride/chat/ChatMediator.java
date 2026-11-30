package kz.campusride.chat;

import kz.campusride.chat.ChatDtos.ChatMessageResponse;
import kz.campusride.common.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Mediator pattern: driver and passengers of a trip never reference each other.
 * They talk only to the mediator, which knows the current members of the trip room,
 * checks who may write and delivers every message to each member. Membership rules
 * (a passenger who cancelled stops receiving messages) live in one place.
 */
public interface ChatMediator {

    int MAX_LENGTH = 1000;

    /**
     * Message from a participant.
     *
     * @param tripId   trip room
     * @param senderId author
     * @param text     message text
     * @return stored message
     */
    ChatMessageResponse send(Long tripId, Long senderId, String text);

    /**
     * System notice about something that happened in the trip.
     *
     * @param tripId    trip room
     * @param notice    what happened
     * @param actorName who caused it, may be null
     */
    void announce(Long tripId, SystemNotice notice, String actorName);

    PageResponse<ChatMessageResponse> history(Long tripId, Long userId, Pageable pageable);

    /**
     * Kinds of system notices, translated on the frontend.
     */
    enum SystemNotice {
        PASSENGER_JOINED,
        PASSENGER_LEFT,
        TRIP_STARTED,
        TRIP_COMPLETED,
        TRIP_CANCELLED
    }
}
