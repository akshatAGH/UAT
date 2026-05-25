package com.upheadmanagment.millmitra.service.challan;

import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.service.challan.ChallanDeliveredQuantityAllocator.ChallanLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ChallanDeliveredQuantityAllocatorTest {

    private static final long DALIA_PRODUCT_ID = 101L;

    @Test
    void allocate_splitDaliaBagRows_distributesProductTotalFifo() {
        List<ChallanLine> lines = List.of(
                new ChallanLine(1L, DALIA_PRODUCT_ID, new BigDecimal("20")),
                new ChallanLine(2L, DALIA_PRODUCT_ID, new BigDecimal("2"))
        );
        Map<Long, BigDecimal> productTotals = Map.of(DALIA_PRODUCT_ID, new BigDecimal("22"));

        Map<Long, BigDecimal> result = ChallanDeliveredQuantityAllocator.allocate(lines, productTotals);

        assertThat(result).containsEntry(1L, new BigDecimal("20"));
        assertThat(result).containsEntry(2L, new BigDecimal("2"));
    }

    @Test
    void allocate_multipleProducts_eachProductIndependent() {
        long pohaId = 201L;
        long blackSaltId = 301L;
        List<ChallanLine> lines = List.of(
                new ChallanLine(10L, pohaId, new BigDecimal("5")),
                new ChallanLine(11L, pohaId, new BigDecimal("3")),
                new ChallanLine(20L, blackSaltId, new BigDecimal("4")),
                new ChallanLine(21L, blackSaltId, new BigDecimal("1"))
        );
        Map<Long, BigDecimal> productTotals = Map.of(
                pohaId, new BigDecimal("8"),
                blackSaltId, new BigDecimal("5"));

        Map<Long, BigDecimal> result = ChallanDeliveredQuantityAllocator.allocate(lines, productTotals);

        assertThat(result).containsEntry(10L, new BigDecimal("5"));
        assertThat(result).containsEntry(11L, new BigDecimal("3"));
        assertThat(result).containsEntry(20L, new BigDecimal("4"));
        assertThat(result).containsEntry(21L, new BigDecimal("1"));
    }

    @Test
    void allocate_partialDelivery_allocatesFifoUntilExhausted() {
        List<ChallanLine> lines = List.of(
                new ChallanLine(1L, DALIA_PRODUCT_ID, new BigDecimal("20")),
                new ChallanLine(2L, DALIA_PRODUCT_ID, new BigDecimal("2"))
        );

        Map<Long, BigDecimal> result = ChallanDeliveredQuantityAllocator.allocate(
                lines, Map.of(DALIA_PRODUCT_ID, new BigDecimal("15")));

        assertThat(result).containsEntry(1L, new BigDecimal("15"));
        assertThat(result).containsEntry(2L, BigDecimal.ZERO);
    }

    @Test
    void reallocateFromStoredValues_correctsDuplicateAggregateOnEachRow() {
        ChallanItem twentyBags = challanItem(1L, new BigDecimal("20"), new BigDecimal("22"));
        ChallanItem twoBags = challanItem(2L, new BigDecimal("2"), new BigDecimal("22"));

        Map<Long, BigDecimal> result = ChallanDeliveredQuantityAllocator.reallocateFromStoredValues(
                List.of(twentyBags, twoBags),
                item -> DALIA_PRODUCT_ID,
                ChallanItem::getQuantityToDispatchInBags);

        assertThat(result).containsEntry(1L, new BigDecimal("20"));
        assertThat(result).containsEntry(2L, new BigDecimal("2"));
    }

    @Test
    void allocate_nullSafeInputs_returnZeroForUnknownLines() {
        Map<Long, BigDecimal> result = ChallanDeliveredQuantityAllocator.allocate(null, null);
        assertThat(result).isEmpty();

        Map<Long, BigDecimal> single = ChallanDeliveredQuantityAllocator.allocate(
                List.of(new ChallanLine(99L, null, null)), Map.of());
        assertThat(single).containsEntry(99L, BigDecimal.ZERO);
    }

    private static ChallanItem challanItem(long id, BigDecimal plannedBags, BigDecimal storedDelivered) {
        ChallanItem item = new ChallanItem();
        item.setId(id);
        item.setQuantityToDispatchInBags(plannedBags);
        item.setActualDeliveredQuantity(storedDelivered);
        item.setSaudaItemId(1000L + id);
        return item;
    }
}
