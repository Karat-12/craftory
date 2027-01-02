package in.crafttory.crafttory_backend.order.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.service.AdminIdentityService;
import in.crafttory.crafttory_backend.order.dto.FinancialEntryRequest;
import in.crafttory.crafttory_backend.order.dto.FinancialEntryView;
import in.crafttory.crafttory_backend.order.dto.FinancialSummaryView;
import in.crafttory.crafttory_backend.order.entity.EnquiryEntity;
import in.crafttory.crafttory_backend.order.entity.FinancialEntryEntity;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.repository.FinancialEntryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinancialService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private final FinancialEntryRepository entries;
    private final EnquiryRepository enquiries;
    private final AdminIdentityService adminIdentity;

    public FinancialService(FinancialEntryRepository entries, EnquiryRepository enquiries,
            AdminIdentityService adminIdentity) {
        this.entries = entries;
        this.enquiries = enquiries;
        this.adminIdentity = adminIdentity;
    }

    @Transactional
    public FinancialEntryView add(UUID enquiryId, FinancialEntryRequest request) {
        if (!enquiries.existsById(enquiryId)) throw notFound();
        String type = request.entryType().trim().toUpperCase(Locale.ROOT);
        String category = request.category() == null ? null : request.category().trim().toUpperCase(Locale.ROOT);
        validate(type, category, request.amount(), request.recordedOn(), request.reason(),
                request.correctionOf() != null);
        if (request.correctionOf() != null) {
            FinancialEntryEntity original = entries.findById(request.correctionOf())
                    .orElseThrow(() -> badRequest("Correction target does not exist"));
            if (!original.getEnquiryId().equals(enquiryId) || !original.getEntryType().equals(type)
                    || !java.util.Objects.equals(original.getCategory(), category))
                throw badRequest("Correction must reference an entry of the same enquiry, type and category");
        }
        FinancialEntryEntity saved = entries.save(new FinancialEntryEntity(UUID.randomUUID(), enquiryId,
                type, category, request.amount(), request.recordedOn(), request.correctionOf(),
                request.reason().trim(), adminIdentity.currentAdminId()));
        return view(saved);
    }

    @Transactional(readOnly = true)
    public List<FinancialEntryView> detail(UUID enquiryId) {
        if (!enquiries.existsById(enquiryId)) throw notFound();
        return entries.findByEnquiryIdOrderByRecordedOnAscCreatedAtAsc(enquiryId).stream()
                .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public FinancialSummaryView summary(LocalDate from, LocalDate to) {
        LocalDate[] range = resolveRange(from, to);
        return summarize(range[0], range[1],
                entries.findByRecordedOnBetweenOrderByRecordedOnAscCreatedAtAsc(range[0], range[1]));
    }

    @Transactional(readOnly = true)
    public List<FinancialEntryView> detail(UUID enquiryId, LocalDate from, LocalDate to) {
        if (!enquiries.existsById(enquiryId)) throw notFound();
        LocalDate[] range = resolveRange(from, to);
        return entries.findByEnquiryIdAndRecordedOnBetweenOrderByRecordedOnAscCreatedAtAsc(
                enquiryId, range[0], range[1]).stream().map(this::view).toList();
    }

    private FinancialSummaryView summarize(LocalDate from, LocalDate to,
            List<FinancialEntryEntity> rows) {
        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        for (FinancialEntryEntity row : rows) {
            if ("COLLECTION".equals(row.getEntryType())) collected = collected.add(row.getAmount());
            else {
                expenses = expenses.add(row.getAmount());
                byCategory.merge(row.getCategory(), row.getAmount(), BigDecimal::add);
            }
        }
        BigDecimal net = collected.subtract(expenses);
        List<FinancialSummaryView.CategoryTotal> categories = new ArrayList<>();
        byCategory.forEach((category, amount) ->
                categories.add(new FinancialSummaryView.CategoryTotal(category, amount)));
        Map<String, Long> orderCounts = new LinkedHashMap<>();
        for (EnquiryStatus status : EnquiryStatus.values())
            orderCounts.put(status.name(), enquiries.countByStatus(status.name()));
        String outcome = net.signum() > 0 ? "PROFIT" : net.signum() < 0 ? "LOSS" : "BREAK_EVEN";
        return new FinancialSummaryView(from, to, "INR", collected, expenses, net, outcome,
                orderCounts, categories);
    }

    private LocalDate[] resolveRange(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.withDayOfMonth(1) : from;
        if (start.isAfter(end)) throw badRequest("from must not be after to");
        return new LocalDate[] {start, end};
    }

    private void validate(String type, String category, BigDecimal amount, LocalDate date, String reason,
            boolean correction) {
        if (!List.of("COLLECTION", "EXPENSE").contains(type))
            throw badRequest("entryType must be COLLECTION or EXPENSE");
        if ("COLLECTION".equals(type) && category != null)
            throw badRequest("Collection entries do not have an expense category");
        if ("EXPENSE".equals(type) && (category == null
                || !List.of("PRODUCT", "WRAPPING", "DELIVERY", "ADDITIONAL", "OTHER").contains(category)))
            throw badRequest("Expense category must be PRODUCT, WRAPPING, DELIVERY, ADDITIONAL or OTHER");
        if (amount == null || amount.signum() == 0 || amount.scale() > 2
                || amount.abs().compareTo(MAX_AMOUNT) > 0) throw badRequest("Amount must be non-zero INR with at most two decimal places");
        if (amount.signum() < 0 && !correction)
            throw badRequest("Negative amounts must correct an existing ledger entry");
        if (date == null || reason == null || reason.isBlank()) throw badRequest("Date and correction reason are required");
    }

    private FinancialEntryView view(FinancialEntryEntity e) {
        return new FinancialEntryView(e.getId(), e.getEnquiryId(), e.getEntryType(), e.getCategory(),
                e.getAmount(), e.getCurrencyCode(), e.getRecordedOn(), e.getCorrectionOf(),
                e.getReason(), e.getCreatedBy(), e.getCreatedAt());
    }
    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ENQUIRY_NOT_FOUND", "The requested enquiry was not found");
    }
    private ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FINANCIAL_ENTRY", message);
    }
}
