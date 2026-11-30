package kz.campusride.chat;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import kz.campusride.chat.ChatDtos.ChatMessageResponse;
import kz.campusride.common.ApiException;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("Mediator pattern: trip chat room")
class TripChatMediatorTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripBookings bookings;
    @Mock
    private ChatMessageRepository messageRepository;
    @Mock
    private UserService userService;
    @Mock
    private SimpMessagingTemplate messaging;

    private TripChatMediator mediator;
    private Trip trip;
    private User passenger;

    @BeforeEach
    void setUp() {
        mediator = new TripChatMediator(tripRepository, bookings, messageRepository, userService, messaging,
                Clock.fixed(NOW, ZoneOffset.UTC));
        trip = trip(10, user(1, Role.DRIVER), 3);
        passenger = user(2, Role.PASSENGER);
        when(tripRepository.findById(10L)).thenReturn(Optional.of(trip));
        lenient().when(bookings.confirmedPassengerIds(10L)).thenReturn(List.of(2L, 3L));
        lenient().when(userService.require(2L)).thenReturn(passenger);
        lenient().when(messageRepository.save(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage message = inv.getArgument(0);
            ReflectionTestUtils.setField(message, "id", 500L);
            return message;
        });
    }

    private String codeOf(Long senderId, String text) {
        try {
            mediator.send(10L, senderId, text);
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldDeliverMessageToEveryMember_includingDriver() {
        ChatMessageResponse sent = mediator.send(10L, 2L, "  Salem!  ");

        assertThat(sent.content()).isEqualTo("Salem!");
        assertThat(sent.senderName()).isEqualTo(passenger.getFullName());
        verify(messaging, times(3)).convertAndSendToUser(anyString(), eq(TripChatMediator.USER_CHAT_QUEUE),
                any(ChatMessageResponse.class));
    }

    @Test
    void shouldNotDeliverToFormerPassenger() {
        mediator.send(10L, 1L, "Hello");

        ArgumentCaptor<String> recipients = ArgumentCaptor.forClass(String.class);
        verify(messaging, times(3)).convertAndSendToUser(recipients.capture(), anyString(), any(Object.class));
        assertThat(recipients.getAllValues()).containsExactlyInAnyOrder("1", "2", "3").doesNotContain("4");
    }

    @Test
    void shouldForbidNonMembers() {
        assertThat(codeOf(4L, "hi")).isEqualTo("NOT_PARTICIPANT");
        verify(messageRepository, never()).save(any());
    }

    @Test
    void shouldRejectBlankAndTooLongMessages() {
        assertThat(codeOf(2L, "   ")).isEqualTo("INVALID_MESSAGE");
        assertThat(codeOf(2L, "x".repeat(ChatMediator.MAX_LENGTH + 1))).isEqualTo("INVALID_MESSAGE");
    }

    @Test
    void shouldBeReadOnly_whenTripCompleted() {
        trip.start();
        trip.complete();

        assertThat(codeOf(2L, "hi")).isEqualTo("CHAT_CLOSED");
    }

    @Test
    void shouldStoreSystemNoticeWithActor() {
        ArgumentCaptor<ChatMessage> saved = ArgumentCaptor.forClass(ChatMessage.class);

        mediator.announce(10L, ChatMediator.SystemNotice.PASSENGER_JOINED, "Aigerim");

        verify(messageRepository).save(saved.capture());
        assertThat(saved.getValue().isSystem()).isTrue();
        assertThat(saved.getValue().getContent()).isEqualTo("PASSENGER_JOINED|Aigerim");
    }
}
