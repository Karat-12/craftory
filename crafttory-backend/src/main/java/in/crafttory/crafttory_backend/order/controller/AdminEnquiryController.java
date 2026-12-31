package in.crafttory.crafttory_backend.order.controller;

import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.order.dto.AdminEnquiryView;
import in.crafttory.crafttory_backend.order.dto.AdminNotesRequest;
import in.crafttory.crafttory_backend.order.dto.StatusRequest;
import in.crafttory.crafttory_backend.order.service.EnquiryService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/enquiries")
public class AdminEnquiryController {
    private final EnquiryService service;
    public AdminEnquiryController(EnquiryService service) { this.service = service; }

    @GetMapping
    public PageResponse<AdminEnquiryView.ListItem> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(status, page, size);
    }

    @GetMapping("/{id}")
    public AdminEnquiryView detail(@PathVariable UUID id) { return service.getAdmin(id); }

    @PatchMapping("/{id}/status")
    public AdminEnquiryView updateStatus(@PathVariable UUID id,
            @Valid @RequestBody StatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/notes")
    public AdminEnquiryView updateNotes(@PathVariable UUID id,
            @Valid @RequestBody AdminNotesRequest request) {
        return service.updateAdminNotes(id, request.notes());
    }
}
