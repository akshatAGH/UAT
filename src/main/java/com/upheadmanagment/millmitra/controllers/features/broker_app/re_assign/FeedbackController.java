package com.upheadmanagment.millmitra.controllers.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign.FeedbackRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.FeedbackResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.re_assign.FeedbackService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("FEEDBACK_CREATE")
    public ResponseEntity<GlobalResponse<FeedbackResponse>> create(@RequestBody FeedbackRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<FeedbackResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.createFeedback(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("FEEDBACK_UPDATE")
    public ResponseEntity<GlobalResponse<FeedbackResponse>> update(@RequestBody FeedbackRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<FeedbackResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.updateFeedback(request));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<GlobalResponse<FeedbackResponse>> getById(@RequestParam Long id) throws AppException {
        GlobalResponse<FeedbackResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.getById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-visit-id")
    public ResponseEntity<GlobalResponse<FeedbackResponse>> getByVisitId(@RequestParam Long visitId) throws AppException {
        GlobalResponse<FeedbackResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.getByVisitId(visitId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<FeedbackResponse>> delete(@RequestParam Long id) throws AppException {
        GlobalResponse<FeedbackResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.deleteFeedback(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAll(@RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(feedbackService.listFeedbacks(page, size));
        return ResponseEntity.ok(response);
    }
}

