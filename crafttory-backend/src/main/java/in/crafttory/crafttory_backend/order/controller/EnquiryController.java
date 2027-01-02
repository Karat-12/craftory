package in.crafttory.crafttory_backend.order.controller;

import in.crafttory.crafttory_backend.order.dto.EnquiryRequest;
import in.crafttory.crafttory_backend.order.dto.EnquiryResponse;
import in.crafttory.crafttory_backend.order.service.EnquiryService;
import in.crafttory.crafttory_backend.common.service.PublicRateLimitService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/enquiries")
public class EnquiryController {
    private final EnquiryService service;
    private final PublicRateLimitService rateLimits;
    public EnquiryController(EnquiryService service, PublicRateLimitService rateLimits) {
        this.service = service;
        this.rateLimits = rateLimits;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnquiryResponse submit(@Valid @RequestBody EnquiryRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            HttpServletRequest httpRequest) {
        rateLimits.check("enquiry-submit", httpRequest.getRemoteAddr(), 10, Duration.ofHours(1));
        return service.submit(request, idempotencyKey);
    }
}
