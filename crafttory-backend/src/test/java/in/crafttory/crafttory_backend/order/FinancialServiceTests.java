package in.crafttory.crafttory_backend.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.service.AdminIdentityService;
import in.crafttory.crafttory_backend.order.dto.FinancialEntryRequest;
import in.crafttory.crafttory_backend.order.entity.FinancialEntryEntity;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.repository.FinancialEntryRepository;
import in.crafttory.crafttory_backend.order.service.FinancialService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FinancialServiceTests {
    @Test
    void negativeAmountsRequireAReferencedCorrection() {
        UUID enquiryId = UUID.randomUUID();
        FinancialEntryRepository entries = mock(FinancialEntryRepository.class);
        EnquiryRepository enquiries = mock(EnquiryRepository.class);
        when(enquiries.existsById(enquiryId)).thenReturn(true);
        FinancialService service = new FinancialService(entries, enquiries, mock(AdminIdentityService.class));

        assertThatThrownBy(() -> service.add(enquiryId, new FinancialEntryRequest(
                "EXPENSE", "PRODUCT", new BigDecimal("-25.00"), LocalDate.now(), null, "Correction")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must correct an existing ledger entry");

        verify(entries, never()).save(any());
    }

    @Test
    void correctionMustStayWithinTheSameExpenseCategory() {
        UUID enquiryId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();
        FinancialEntryRepository entries = mock(FinancialEntryRepository.class);
        EnquiryRepository enquiries = mock(EnquiryRepository.class);
        when(enquiries.existsById(enquiryId)).thenReturn(true);
        when(entries.findById(entryId)).thenReturn(Optional.of(new FinancialEntryEntity(entryId,
                enquiryId, "EXPENSE", "PRODUCT", new BigDecimal("100.00"), LocalDate.now(),
                null, "Product purchase", UUID.randomUUID())));
        FinancialService service = new FinancialService(entries, enquiries, mock(AdminIdentityService.class));

        assertThatThrownBy(() -> service.add(enquiryId, new FinancialEntryRequest(
                "EXPENSE", "WRAPPING", new BigDecimal("-25.00"), LocalDate.now(), entryId, "Correction")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("same enquiry, type and category");

        verify(entries, never()).save(any());
    }

    @Test
    void summaryUsesActualCollectionsAndExpenseLedgerEntries() {
        FinancialEntryRepository entries = mock(FinancialEntryRepository.class);
        when(entries.findByRecordedOnBetweenOrderByRecordedOnAscCreatedAtAsc(
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31)))
                .thenReturn(List.of(
                        new FinancialEntryEntity(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                                "COLLECTION", null, new BigDecimal("500.00"), LocalDate.of(2027, 1, 2),
                                null, "Advance collected", java.util.UUID.randomUUID()),
                        new FinancialEntryEntity(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                                "EXPENSE", "PRODUCT", new BigDecimal("350.00"), LocalDate.of(2027, 1, 3),
                                null, "Product purchase", java.util.UUID.randomUUID()),
                        new FinancialEntryEntity(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                                "EXPENSE", "DELIVERY", new BigDecimal("50.00"), LocalDate.of(2027, 1, 4),
                                null, "Courier", java.util.UUID.randomUUID())));
        FinancialService service = new FinancialService(entries, mock(EnquiryRepository.class),
                mock(AdminIdentityService.class));

        var summary = service.summary(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));

        assertThat(summary.collected()).isEqualByComparingTo("500.00");
        assertThat(summary.expenses()).isEqualByComparingTo("400.00");
        assertThat(summary.profitOrLoss()).isEqualByComparingTo("100.00");
        assertThat(summary.outcome()).isEqualTo("PROFIT");
        assertThat(summary.expensesByCategory()).hasSize(2);
    }
}
