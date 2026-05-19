package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WheatStockServiceTest {

    @Mock
    private WheatStockRepo wheatStockRepo;

    @Spy
    @InjectMocks
    private WheatStockService wheatStockService;

    @Test
    void addReceivedForDate_savesReceivedAmountAndFlushesImmediately() {
        LocalDateTime receivedAt = LocalDate.of(2026, 5, 10).atTime(14, 35);
        BigDecimal deltaKg = new BigDecimal("25090");
        LocalDateTime dayStart = receivedAt.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = receivedAt.toLocalDate().atTime(23, 59, 59);

        doNothing().when(wheatStockService).recascadeOpeningFromDate(any());
        when(wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd)).thenReturn(List.of());
        when(wheatStockRepo.findLatestBeforeDate(dayStart)).thenReturn(Optional.empty());
        when(wheatStockRepo.saveAndFlush(any(WheatStockEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        wheatStockService.addReceivedForDate(receivedAt, deltaKg);

        ArgumentCaptor<WheatStockEntity> captor = ArgumentCaptor.forClass(WheatStockEntity.class);
        verify(wheatStockRepo).saveAndFlush(captor.capture());
        WheatStockEntity saved = captor.getValue();

        assertThat(saved.getReceived()).isEqualByComparingTo(deltaKg);
        assertThat(saved.getCreatedAt()).isEqualTo(dayStart);
        verify(wheatStockService).recascadeOpeningFromDate(receivedAt.toLocalDate());
    }

    @Test
    void addReceivedForDate_keepsPersistedReceivedWhenRecascadeFails() {
        LocalDateTime receivedAt = LocalDate.of(2026, 5, 10).atTime(14, 35);
        BigDecimal deltaKg = new BigDecimal("25090");
        LocalDateTime dayStart = receivedAt.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = receivedAt.toLocalDate().atTime(23, 59, 59);

        doThrow(new RuntimeException("boom")).when(wheatStockService).recascadeOpeningFromDate(any());
        when(wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(dayStart, dayEnd)).thenReturn(List.of());
        when(wheatStockRepo.findLatestBeforeDate(dayStart)).thenReturn(Optional.empty());
        when(wheatStockRepo.saveAndFlush(any(WheatStockEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> wheatStockService.addReceivedForDate(receivedAt, deltaKg));

        ArgumentCaptor<WheatStockEntity> captor = ArgumentCaptor.forClass(WheatStockEntity.class);
        verify(wheatStockRepo).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getReceived()).isEqualByComparingTo(deltaKg);
    }
}
