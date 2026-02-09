package com.upheadmanagment.millmitra.service.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign.FeedbackRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.FeedbackResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Feedback;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.FeedbackRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class FeedbackService extends BrokerAppBaseService {

    private final FeedbackRepo feedbackRepo;
    private final VisitRepo visitRepo;

    public FeedbackResponse createFeedback(FeedbackRequest request) throws AppException, InvalidArgumentException {
        Feedback feedback = modelMapper.map(request, Feedback.class);
        feedback.setDeleted(false);
        if (request.getVisitId() != null) {
            Visit visit = visitRepo.findByIdAndDeletedFalse(request.getVisitId())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
            feedback.setVisit(visit);
        }
        Feedback saved = feedbackRepo.save(feedback);
        return mapToDTO(saved);
    }

    public FeedbackResponse updateFeedback(FeedbackRequest request) throws AppException, InvalidArgumentException {
        Feedback existing = feedbackRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        PartialUpdateUtil.updateIfNotNull(request.getVisitRating(), existing::setVisitRating);
        PartialUpdateUtil.updateIfNotNull(request.getFeedbackNotes(), existing::setFeedbackNotes);
        PartialUpdateUtil.updateIfNotNull(request.getImageUrl(), existing::setImageUrl);
        PartialUpdateUtil.updateIfNotNull(request.getRevisitReason(), existing::setRevisitReason);

        Feedback updated = feedbackRepo.save(existing);
        return mapToDTO(updated);
    }

    public FeedbackResponse getById(Long id) throws AppException {
        Feedback feedback = feedbackRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        return mapToDTO(feedback);
    }

    public FeedbackResponse getByVisitId(Long visitId) throws AppException {
        Feedback feedback = feedbackRepo.findByVisit_IdAndDeletedFalse(visitId)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        return mapToDTO(feedback);
    }

    public FeedbackResponse deleteFeedback(Long id) throws AppException {
        Feedback feedback = feedbackRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        feedback.setDeleted(true);
        Feedback deleted = feedbackRepo.save(feedback);
        return mapToDTO(deleted);
    }

    public CustomResponseWithPage<List<FeedbackResponse>, HashMap<String, Integer>> listFeedbacks(Integer page, Integer size) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<Feedback> feedbackPage = feedbackRepo.findAllByDeletedFalse(pageable);
        List<FeedbackResponse> responses = feedbackPage.getContent().stream().map(this::mapToDTO).toList();
        HashMap<String, Integer> meta = new HashMap<>();
        meta.put("count", responses.size());
        return new CustomResponseWithPage<>(responses, new Pagination(feedbackPage.getNumber(), feedbackPage.getTotalElements(), feedbackPage.getTotalPages()), meta);
    }

}
