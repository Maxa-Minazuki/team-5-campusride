package kz.campusride.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import kz.campusride.security.AuthUser;
import kz.campusride.user.dto.UserDtos.FacultyResponse;
import kz.campusride.user.dto.UserDtos.PublicUserResponse;
import kz.campusride.user.dto.UserDtos.UpdateProfileRequest;
import kz.campusride.user.dto.UserDtos.UserResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profiles and reference data.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Users", description = "Profiles and faculties")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/me")
    @Operation(summary = "Current user profile")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return userService.me(user.id());
    }

    @PutMapping("/users/me")
    @Operation(summary = "Update current user profile")
    public UserResponse update(@AuthenticationPrincipal AuthUser user,
                               @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(user.id(), request);
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Public profile of another user (no contact data)")
    public PublicUserResponse profile(@PathVariable Long id) {
        return userService.publicProfile(id);
    }

    @GetMapping("/faculties")
    @Operation(summary = "List of university faculties")
    public List<FacultyResponse> faculties() {
        return userService.faculties();
    }
}
