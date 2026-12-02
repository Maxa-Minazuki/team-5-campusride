package kz.campusride.complaint;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.campusride.common.PageResponse;
import kz.campusride.complaint.ComplaintDtos.ComplaintResponse;
import kz.campusride.complaint.ComplaintDtos.CreateComplaintRequest;
import kz.campusride.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Complaint endpoints: participants file, administrators review.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Complaints", description = "Safety reports about trip participants")
public class ComplaintController {

    private final ComplaintService service;

    public ComplaintController(ComplaintService service) {
        this.service = service;
    }

    @PostMapping("/trips/{tripId}/complaints")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Report another participant of the trip")
    public ComplaintResponse file(@AuthenticationPrincipal AuthUser user, @PathVariable Long tripId,
                                  @Valid @RequestBody CreateComplaintRequest request) {
        return service.file(tripId, user.id(), request);
    }

    @GetMapping("/admin/complaints")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Complaints by status, newest first (ADMIN)")
    public PageResponse<ComplaintResponse> list(@RequestParam(defaultValue = "OPEN") ComplaintStatus status,
                                                @ParameterObject Pageable pageable) {
        return service.list(status, pageable);
    }

    @PostMapping("/admin/complaints/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mark a complaint as reviewed (ADMIN)")
    public ComplaintResponse resolve(@PathVariable Long id) {
        return service.resolve(id);
    }
}
