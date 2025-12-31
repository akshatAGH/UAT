package com.upheadmanagment.millmitra.controllers.features.broker_app.expense;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.expense.ExpenseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/expense")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<ExpenseResponse>> createExpense(@RequestBody ExpenseRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<ExpenseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.createExpense(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    public ResponseEntity<GlobalResponse<ExpenseResponse>> updateExpense(@RequestBody ExpenseRequest request) throws EntityNotFoundException {
        GlobalResponse<ExpenseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.updateExpense(request));
        return ResponseEntity.ok(response);
    }

}

