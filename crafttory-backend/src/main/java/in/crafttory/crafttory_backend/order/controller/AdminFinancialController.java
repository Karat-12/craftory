package in.crafttory.crafttory_backend.order.controller;

import in.crafttory.crafttory_backend.order.dto.FinancialEntryRequest;
import in.crafttory.crafttory_backend.order.dto.FinancialEntryView;
import in.crafttory.crafttory_backend.order.dto.FinancialSummaryView;
import in.crafttory.crafttory_backend.order.service.FinancialService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminFinancialController {
    private final FinancialService financials;
    public AdminFinancialController(FinancialService financials) { this.financials = financials; }

    @GetMapping({"/financials", "/reports/financials", "/dashboard"})
    public FinancialSummaryView summary(@RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return financials.summary(from, to);
    }

    @GetMapping("/financials/enquiries/{enquiryId}")
    public List<FinancialEntryView> detail(@PathVariable UUID enquiryId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null && to == null) return financials.detail(enquiryId);
        return financials.detail(enquiryId, from, to);
    }

    @PostMapping("/financials/enquiries/{enquiryId}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public FinancialEntryView add(@PathVariable UUID enquiryId,
            @Valid @RequestBody FinancialEntryRequest request) {
        return financials.add(enquiryId, request);
    }
}
