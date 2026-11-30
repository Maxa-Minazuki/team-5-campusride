package kz.campusride.chat;

import java.time.Clock;
import java.util.LinkedHashSet;
import java.util.Set;
import kz.campusride.chat.ChatDtos.ChatMessageResponse;
import kz.campusride.common.AfterCommit;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.common.PageResponse;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trip room mediator. Members are the driver and the confirmed passengers at the
 * moment of delivery, so membership changes take effect immediately.
 */
@Service
public class TripChatMediator implements ChatMediator {

    static final String USER_CHAT_QUEUE = "/queue/chat";
    private static final String NOTICE_SEPARATOR = "|";

    private final TripRepository tripRepository;
    private final TripBookings bookings;
    private final ChatMessageRepository messageRepository;
    private final UserService userService;
    private final SimpMessagingTemplate messaging;
    private final Clock clock;

    public TripChatMediator(TripRepository tripRepository, TripBookings bookings,
                            ChatMessageRepository messageRepository, UserService userService,
                            SimpMessagingTemplate messaging, Clock clock) {
        this.tripRepository = tripRepository;
        this.bookings = bookings;
        this.messageRepository = messageRepository;
        this.userService = userService;
        this.messaging = messaging;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ChatMessageResponse send(Long tripId, Long senderId, String text) {
        Trip trip = loadTrip(tripId);
        requireMember(trip, senderId);
        if (!trip.isChatOpen()) {
            throw new ConflictException("CHAT_CLOSED", "Chat is read-only for a trip in status " + trip.getStatus());
        }
        String content = text == null ? "" : text.strip();
        if (content.isEmpty() || content.length() > MAX_LENGTH) {
            throw new BadRequestException("INVALID_MESSAGE", "Message must be 1-" + MAX_LENGTH + " characters");
        }
        User sender = userService.require(senderId);
        ChatMessage saved = messageRepository.save(ChatMessage.fromUser(trip, sender, content, clock.instant()));
        return deliver(trip, saved);
    }

    @Override
    @Transactional
    public void announce(Long tripId, SystemNotice notice, String actorName) {
        Trip trip = loadTrip(tripId);
        String content = actorName == null ? notice.name() : notice.name() + NOTICE_SEPARATOR + actorName;
        deliver(trip, messageRepository.save(ChatMessage.systemNotice(trip, content, clock.instant())));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ChatMessageResponse> history(Long tripId, Long userId, Pageable pageable) {
        requireMember(loadTrip(tripId), userId);
        return PageResponse.from(messageRepository.findByTripIdOrderByCreatedAtDescIdDesc(tripId, pageable),
                ChatMessageResponse::from);
    }

    Set<Long> members(Trip trip) {
        Set<Long> members = new LinkedHashSet<>();
        members.add(trip.getDriver().getId());
        members.addAll(bookings.confirmedPassengerIds(trip.getId()));
        return members;
    }

    private ChatMessageResponse deliver(Trip trip, ChatMessage message) {
        ChatMessageResponse response = ChatMessageResponse.from(message);
        Set<Long> recipients = members(trip);
        AfterCommit.run(() -> recipients.forEach(userId ->
                messaging.convertAndSendToUser(String.valueOf(userId), USER_CHAT_QUEUE, response)));
        return response;
    }

    private void requireMember(Trip trip, Long userId) {
        if (!members(trip).contains(userId)) {
            throw new ForbiddenException("NOT_PARTICIPANT",
                    "Only the driver and confirmed passengers can use the chat");
        }
    }

    private Trip loadTrip(Long tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
    }
}
