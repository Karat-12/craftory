package in.crafttory.crafttory_backend.order.controller;

import in.crafttory.crafttory_backend.order.dto.QuoteDecisionRequest;
import in.crafttory.crafttory_backend.order.dto.QuoteRequest;
import in.crafttory.crafttory_backend.order.dto.QuoteView;
import in.crafttory.crafttory_backend.order.service.QuoteService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/enquiries/{enquiryId}/quotations")
public class AdminQuoteController {
    private final QuoteService quotes;

    public AdminQuoteController(QuoteService quotes) { this.quotes = quotes; }

    @GetMapping
    public List<QuoteView> list(@PathVariable UUID enquiryId) { return quotes.list(enquiryId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteView create(@PathVariable UUID enquiryId, @Valid @RequestBody QuoteRequest request) {
        return quotes.create(enquiryId, request);
    }

    @PostMapping("/{quoteId}/send")
    public QuoteView send(@PathVariable UUID enquiryId, @PathVariable UUID quoteId) {
        return quotes.send(enquiryId, quoteId);
    }

    @PostMapping("/{quoteId}/decision")
    public QuoteView decide(@PathVariable UUID enquiryId, @PathVariable UUID quoteId,
            @Valid @RequestBody QuoteDecisionRequest request) {
        return quotes.decide(enquiryId, quoteId, request);
    }
}
