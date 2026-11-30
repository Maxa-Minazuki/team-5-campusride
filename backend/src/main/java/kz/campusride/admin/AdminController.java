package kz.campusride.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kz.campusride.admin.AdminService.AdminUser;
import kz.campusride.admin.AdminService.Stats;
import kz.campusride.common.PageResponse;
import kz.campusride.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrator endpoints.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Statistics and account moderation (ADMIN only)")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Platform statistics")
    public Stats stats() {
        return adminService.stats();
    }

    @GetMapping("/users")
    @Operation(summary = "All users, newest first")
    public PageResponse<AdminUser> users(@ParameterObject Pageable pageable) {
        return adminService.users(pageable);
    }

    @PatchMapping("/users/{id}/status")
    @Operation(summary = "Block or unblock a user")
    public AdminUser setStatus(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                               @Valid @RequestBody StatusRequest request) {
        return adminService.setEnabled(admin.id(), id, request.enabled());
    }

    /**
     * New account state.
     *
     * @param enabled true to unblock, false to block
     */
    public record StatusRequest(@NotNull Boolean enabled) {
    }
}
