package com.upheadmanagment.millmitra.repository.features.broker_app.expense;

import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExpenseRepo extends JpaRepository<Expense, Long> {
    Optional<Expense> findByIdAndDeletedFalse(Long id);

//    List<Expense> findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId);
//
//    List<Expense> findAllByUserIdAndDeletedFalseAndCreatedAtBetweenOrderByCreatedAtDesc(Long userId, LocalDateTime from, LocalDateTime to);
}

