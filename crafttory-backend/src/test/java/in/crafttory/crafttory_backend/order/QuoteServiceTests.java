package in.crafttory.crafttory_backend.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.order.dto.QuoteDecisionRequest;
import in.crafttory.crafttory_backend.order.entity.EnquiryEntity;
import in.crafttory.crafttory_backend.order.entity.QuoteRevisionEntity;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.repository.QuoteRevisionRepository;
import in.crafttory.crafttory_backend.order.service.QuoteService;
import in.crafttory.crafttory_backend.common.service.AdminIdentityService;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuoteServiceTests {
    @Test
    void acceptedQuoteBecomesConfirmedAndStoresSeparateAcceptedAmount() {
        UUID enquiryId = UUID.randomUUID();
        UUID quoteId = UUID.randomUUID();
        EnquiryEntity enquiry = enquiry(enquiryId);
        enquiry.updateStatus("AWAITING_CUSTOMER_CONFIRMATION");
        QuoteRevisionEntity quote = new QuoteRevisionEntity(quoteId, enquiryId, 1,
                new BigDecimal("1250.00"), "Delivery included", UUID.randomUUID());
        quote.markSent();
        EnquiryRepository enquiries = mock(EnquiryRepository.class);
        QuoteRevisionRepository quotes = mock(QuoteRevisionRepository.class);
        when(enquiries.findForUpdate(enquiryId)).thenReturn(Optional.of(enquiry));
        when(quotes.findForUpdate(quoteId, enquiryId)).thenReturn(Optional.of(quote));
        when(quotes.findTopByEnquiryIdOrderByRevisionNumberDesc(enquiryId)).thenReturn(Optional.of(quote));
        QuoteService service = new QuoteService(enquiries, quotes, mock(EntityManager.class),
                mock(AdminIdentityService.class));

        service.decide(enquiryId, quoteId, new QuoteDecisionRequest("accepted", "whatsapp", "Customer confirmed"));

        assertThat(enquiry.getStatus()).isEqualTo("CONFIRMED");
        assertThat(enquiry.getAcceptedAmount()).isEqualByComparingTo("1250.00");
        assertThat(quote.getDecision()).isEqualTo("ACCEPTED");
        assertThat(quote.getDecisionChannel()).isEqualTo("WHATSAPP");
    }

    @Test
    void rejectedQuoteRemainsRecordedWhileEnquiryIsCancelled() {
        UUID enquiryId = UUID.randomUUID();
        UUID quoteId = UUID.randomUUID();
        EnquiryEntity enquiry = enquiry(enquiryId);
        enquiry.updateStatus("AWAITING_CUSTOMER_CONFIRMATION");
        QuoteRevisionEntity quote = new QuoteRevisionEntity(quoteId, enquiryId, 1,
                new BigDecimal("1250.00"), null, UUID.randomUUID());
        quote.markSent();
        EnquiryRepository enquiries = mock(EnquiryRepository.class);
        QuoteRevisionRepository quotes = mock(QuoteRevisionRepository.class);
        when(enquiries.findForUpdate(enquiryId)).thenReturn(Optional.of(enquiry));
        when(quotes.findForUpdate(quoteId, enquiryId)).thenReturn(Optional.of(quote));
        when(quotes.findTopByEnquiryIdOrderByRevisionNumberDesc(enquiryId)).thenReturn(Optional.of(quote));
        QuoteService service = new QuoteService(enquiries, quotes, mock(EntityManager.class),
                mock(AdminIdentityService.class));

        service.decide(enquiryId, quoteId, new QuoteDecisionRequest("REJECTED", "PHONE", "Budget changed"));

        assertThat(enquiry.getStatus()).isEqualTo("CANCELLED");
        assertThat(quote.getDecision()).isEqualTo("REJECTED");
        assertThat(quote.getDecisionReason()).isEqualTo("Budget changed");
    }

    private EnquiryEntity enquiry(UUID id) {
        return new EnquiryEntity(id, "Customer", "9999999999", "person@example.test", null, null, null,
                null, null, null, null, null, null, true, null, null, null,
                null, null, true);
    }
}
