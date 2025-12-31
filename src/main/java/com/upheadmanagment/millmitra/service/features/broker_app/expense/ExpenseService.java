package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ExpenseService extends BrokerAppBaseService {

    private final ExpenseRepo expenseRepo;

    public ExpenseResponse createExpense(ExpenseRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        Expense entity = modelMapper.map(request, Expense.class);
        entity.setDeleted(false);
        entity.setCreatedBy(user.getId());
        entity.setCreatedAt(LocalDateTime.now());
        if(Objects.isNull(request.getExpenseType())) {
            entity.setExpenseType(ExpenseType.OTHER_EXPENSES);
        }
        Expense saved = expenseRepo.save(entity);
        return mapToDTO(saved);
    }

    public ExpenseResponse updateExpense(ExpenseRequest request) throws EntityNotFoundException {
        Expense entity = expenseRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getExpenseType(), entity::setExpenseType);
        PartialUpdateUtil.updateIfNotNull(request.getAmount(), entity::setAmount);
        PartialUpdateUtil.updateIfNotNull(request.getRemarks(), entity::setRemarks);
        PartialUpdateUtil.updateIfNotNull(request.getImageUrl(), entity::setImageUrl);
        Expense updated = expenseRepo.save(entity);
        return mapToDTO(updated);
    }


}
