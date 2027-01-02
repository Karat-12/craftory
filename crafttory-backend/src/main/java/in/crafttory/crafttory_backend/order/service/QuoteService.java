package in.crafttory.crafttory_backend.order.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.service.AdminIdentityService;
import in.crafttory.crafttory_backend.order.dto.QuoteDecisionRequest;
import in.crafttory.crafttory_backend.order.dto.QuoteRequest;
import in.crafttory.crafttory_backend.order.dto.QuoteView;
import in.crafttory.crafttory_backend.order.entity.EnquiryEntity;
import in.crafttory.crafttory_backend.order.entity.OrderOutboxEntity;
import in.crafttory.crafttory_backend.order.entity.QuoteRevisionEntity;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.repository.QuoteRevisionRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

@Service
public class QuoteService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private final EnquiryRepository enquiries;
    private final QuoteRevisionRepository quotes;
    private final EntityManager entityManager;
    private final AdminIdentityService adminIdentity;

    public QuoteService(EnquiryRepository enquiries, QuoteRevisionRepository quotes,
            EntityManager entityManager, AdminIdentityService adminIdentity) {
        this.enquiries = enquiries;
        this.quotes = quotes;
        this.entityManager = entityManager;
        this.adminIdentity = adminIdentity;
    }

    @Transactional(readOnly = true)
    public List<QuoteView> list(UUID enquiryId) {
        requireEnquiry(enquiryId);
        return quotes.findByEnquiryIdOrderByRevisionNumberDesc(enquiryId).stream().map(this::view).toList();
    }

    @Transactional
    public QuoteView create(UUID enquiryId, QuoteRequest request) {
        EnquiryEntity enquiry = enquiries.findForUpdate(enquiryId).orElseThrow(this::notFound);
        QuoteRevisionEntity previous = quotes.findTopByEnquiryIdOrderByRevisionNumberDesc(enquiryId)
                .orElse(null);
        boolean revisingRejectedQuote = "CANCELLED".equals(enquiry.getStatus())
                && previous != null && "REJECTED".equals(previous.getDecision());
        if (!revisingRejectedQuote
                && !List.of("NEW", "CONTACTED", "QUOTATION_PREPARED", "AWAITING_CUSTOMER_CONFIRMATION")
                        .contains(enquiry.getStatus()))
            throw conflict("A quotation cannot be revised in the current enquiry status");
        validateAmount(request.amount());
        if (previous != null && List.of("PREPARED", "SENT").contains(previous.getDecision()))
            previous.supersede();
        int revision = previous == null ? 1 : previous.getRevisionNumber() + 1;
        QuoteRevisionEntity quote = quotes.save(new QuoteRevisionEntity(UUID.randomUUID(), enquiryId,
                revision, request.amount(), clean(request.customerFacingNotes()),
                adminIdentity.currentAdminId()));
        enquiry.updateCustomerFacingNotes(clean(request.customerFacingNotes()));
        if (List.of("NEW", "CONTACTED", "AWAITING_CUSTOMER_CONFIRMATION", "CANCELLED")
                .contains(enquiry.getStatus()))
            enquiry.updateStatus(EnquiryStatus.QUOTATION_PREPARED.name());
        return view(quote);
    }

    @Transactional
    public QuoteView send(UUID enquiryId, UUID quoteId) {
        EnquiryEntity enquiry = enquiries.findForUpdate(enquiryId).orElseThrow(this::notFound);
        QuoteRevisionEntity quote = quotes.findForUpdate(quoteId, enquiryId).orElseThrow(this::quoteNotFound);
        if (quotes.findTopByEnquiryIdOrderByRevisionNumberDesc(enquiryId)
                .map(latest -> !latest.getId().equals(quoteId)).orElse(true))
            throw conflict("Only the latest quotation revision can be sent");
        if (!"QUOTATION_PREPARED".equals(enquiry.getStatus())
                || !"PREPARED".equals(quote.getDecision()))
            throw conflict("Only a prepared quotation can be sent");
        quote.markSent();
        enquiry.updateCustomerFacingNotes(quote.getCustomerFacingNotes());
        enquiry.updateStatus(EnquiryStatus.AWAITING_CUSTOMER_CONFIRMATION.name());
        ObjectNode payload = JsonNodeFactory.instance.objectNode();
        payload.put("referenceCode", enquiry.getReferenceCode());
        payload.put("customerName", enquiry.getCustomerName());
        payload.put("customerEmail", enquiry.getCustomerEmail());
        payload.put("quoteAmount", quote.getAmount().toPlainString());
        payload.put("customerFacingNotes", quote.getCustomerFacingNotes() == null
                ? "" : quote.getCustomerFacingNotes());
        entityManager.persist(new OrderOutboxEntity(UUID.randomUUID(), enquiryId, "QUOTE_SENT",
                "quote:" + quote.getId() + ":sent", payload));
        return view(quote);
    }

    @Transactional
    public QuoteView decide(UUID enquiryId, UUID quoteId, QuoteDecisionRequest request) {
        EnquiryEntity enquiry = enquiries.findForUpdate(enquiryId).orElseThrow(this::notFound);
        QuoteRevisionEntity quote = quotes.findForUpdate(quoteId, enquiryId).orElseThrow(this::quoteNotFound);
        if (quotes.findTopByEnquiryIdOrderByRevisionNumberDesc(enquiryId)
                .map(latest -> !latest.getId().equals(quoteId)).orElse(true))
            throw conflict("Only the latest quotation revision can be decided");
        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        String channel = request.channel().trim().toUpperCase(Locale.ROOT);
        if (!"AWAITING_CUSTOMER_CONFIRMATION".equals(enquiry.getStatus())
                || !"SENT".equals(quote.getDecision()))
            throw conflict("Only a sent quotation can be accepted or rejected");
        if (!List.of("ACCEPTED", "REJECTED").contains(decision))
            throw badRequest("Decision must be ACCEPTED or REJECTED");
        if (!List.of("PHONE", "WHATSAPP", "EMAIL", "ADMIN").contains(channel))
            throw badRequest("Channel must be PHONE, WHATSAPP, EMAIL or ADMIN");
        quote.decide(decision, channel, clean(request.reason()));
        if ("ACCEPTED".equals(decision)) {
            enquiry.setAcceptedAmount(quote.getAmount());
            enquiry.updateStatus(EnquiryStatus.CONFIRMED.name());
        } else {
            enquiry.setAcceptedAmount(null);
            enquiry.updateStatus(EnquiryStatus.CANCELLED.name());
        }
        return view(quote);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0)
            throw badRequest("Quotation amount must be positive INR with at most two decimal places");
    }

    private EnquiryEntity requireEnquiry(UUID id) {
        return enquiries.findById(id).orElseThrow(this::notFound);
    }

    private QuoteView view(QuoteRevisionEntity quote) {
        return new QuoteView(quote.getId(), quote.getRevisionNumber(), quote.getAmount(),
                quote.getCurrencyCode(), quote.getCustomerFacingNotes(), quote.getDecision(),
                quote.getDecisionChannel(), quote.getDecisionReason(), quote.getCreatedBy(), quote.getCreatedAt(),
                quote.getSentAt(), quote.getDecidedAt());
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ENQUIRY_NOT_FOUND", "The requested enquiry was not found");
    }
    private ApiException quoteNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "The requested quotation was not found");
    }
    private ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QUOTE", message);
    }
    private ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "INVALID_QUOTE_TRANSITION", message);
    }
}
