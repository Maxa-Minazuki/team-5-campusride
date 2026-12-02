package kz.campusride.telegram;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.campusride.security.AuthUser;
import kz.campusride.telegram.TelegramService.LinkResponse;
import kz.campusride.telegram.TelegramService.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Telegram notifications of the current user.
 */
@RestController
@RequestMapping("/api/v1/telegram")
@Tag(name = "Telegram", description = "Duplicate notifications to a Telegram chat")
public class TelegramController {

    private final TelegramService service;

    public TelegramController(TelegramService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Whether the bot is available and linked")
    public Status status(@AuthenticationPrincipal AuthUser user) {
        return service.status(user.id());
    }

    @PostMapping("/link")
    @Operation(summary = "Get a one-time t.me link that connects this account to the bot")
    public LinkResponse link(@AuthenticationPrincipal AuthUser user) {
        return service.startLink(user.id());
    }

    @DeleteMapping("/link")
    @Operation(summary = "Stop Telegram notifications")
    public ResponseEntity<Void> unlink(@AuthenticationPrincipal AuthUser user) {
        service.unlink(user.id());
        return ResponseEntity.noContent().build();
    }
}
