package kz.campusride.telegram;

import java.util.EnumMap;
import java.util.Map;
import kz.campusride.notification.NotificationService.NotificationResponse;
import kz.campusride.notification.NotificationType;

/**
 * Kazakh texts of Telegram notifications. {actor} is replaced with the person who caused it.
 */
final class TelegramMessages {

    static final String LINKED = "✅ CampusRide хабарламалары қосылды. "
            + "Енді брондау мен сапар туралы осында хабар аласыз.";
    static final String UNKNOWN_CODE = "Сілтеме ескірген. "
            + "Сайттағы Профиль бетінен «Telegram қосу» батырмасын қайта басыңыз.";
    static final String HELLO = "Сәлем! Бұл CampusRide боты. Хабарламаларды қосу үшін "
            + "сайттағы Профиль бетінде «Telegram қосу» батырмасын басыңыз.";

    private static final Map<NotificationType, String> TEXTS = new EnumMap<>(NotificationType.class);

    static {
        TEXTS.put(NotificationType.BOOKING_REQUESTED, "🙋 {actor} сіздің сапарыңызға орын сұрады");
        TEXTS.put(NotificationType.BOOKING_CONFIRMED, "✅ Жүргізуші брондауыңызды растады");
        TEXTS.put(NotificationType.BOOKING_REJECTED, "❌ Жүргізуші брондаудан бас тартты");
        TEXTS.put(NotificationType.BOOKING_CANCELLED, "↩️ {actor} брондауын болдырмады");
        TEXTS.put(NotificationType.TRIP_STARTED, "🚗 Сапар басталды");
        TEXTS.put(NotificationType.TRIP_COMPLETED, "🏁 Сапар аяқталды — қатысушыларды бағалаңыз");
        TEXTS.put(NotificationType.TRIP_CANCELLED, "⚠️ Сапар болдырылмады");
        TEXTS.put(NotificationType.COMPLAINT_FILED, "🛡 Жаңа шағым: {actor}");
    }

    private TelegramMessages() {
    }

    static String format(NotificationResponse notification, String publicUrl) {
        String actor = notification.actorName() == null ? "" : notification.actorName();
        String text = TEXTS.getOrDefault(notification.type(), notification.type().name()).replace("{actor}", actor);
        if (notification.tripId() != null) {
            text += "\n" + publicUrl + "/trips/" + notification.tripId();
        }
        return text;
    }
}
