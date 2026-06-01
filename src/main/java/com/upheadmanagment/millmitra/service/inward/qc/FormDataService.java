/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward.qc;

import com.upheadmanagment.millmitra.dto.request_response.inward.record.DeclareFieldValue;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.*;
import com.upheadmanagment.millmitra.entity.settings.dynamic_form.*;
import com.upheadmanagment.millmitra.enums.purchase.form.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inward.UserAnswersRepo;
import com.upheadmanagment.millmitra.repository.setting.ElementTemplateRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsAnswersRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsTemplateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

@Slf4j
@Service
public class FormDataService {

    private static final Pattern ACCESS_KEY_TOKEN = Pattern.compile("[A-Za-z0-9]+");

    @Autowired
    private ElementTemplateRepo elementTemplateRepo;
    @Autowired
    private QuestionsAnswersRepo questionsAnswersRepo;
    @Autowired
    private QuestionsRepo questionsRepo;
    @Autowired
    private QuestionsTemplateRepo questionsTemplateRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private UserAnswersRepo userAnswersRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private BrokerRepo brokerRepo;

    /**
     * createDynamicForm
     * <p>
     * Creates a dynamic form by generating an element template and associated question templates.
     * <p>
     * Logic:
     * - Validates if the form already exists.
     * - Deactivates existing templates of the same type.
     * - Saves the new element template and its associated question templates.
     * - Maps and returns the created element template as a DTO.
     *
     * @param elementTemplateDTO the DTO containing details of the element template to be created
     * @return the created element template as a DTO
     * @throws InvalidArgumentException if the form already exists or validation fails
     */
    @Transactional
    public ElementTemplateDTO createDynamicForm(ElementTemplateDTO elementTemplateDTO) throws InvalidArgumentException {
        // Step 1: Generate Element Template
        if (elementTemplateRepo.existsByFormNameAndVersionAndElementType(elementTemplateDTO.getFormName(), elementTemplateDTO.getVersion(), ElementType.valueOf(elementTemplateDTO.getElementType()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("FormDataService.uploadFormData.InvalidArgumentException.message", null));
        }

        elementTemplateRepo.findAllByElementTypeAndActiveTrue(ElementType.valueOf(elementTemplateDTO.getElementType())).forEach(elementTemplate -> {
            elementTemplate.setActive(false);
            elementTemplateRepo.save(elementTemplate);
        });

        String version;
        if (StringUtils.hasLength(elementTemplateDTO.getVersion())) {
            version = elementTemplateDTO.getVersion();
        } else {
            version = "0.0.1";
        }

        ElementTemplate elementTemplate = elementTemplateRepo.save(ElementTemplate.builder()
                .formName(elementTemplateDTO.getFormName())
                .formNameHindi(elementTemplateDTO.getFormNameHindi())
                .version(version)
                .parentVersion(null)
                .active(true)
                .elementType(ElementType.valueOf(elementTemplateDTO.getElementType()))
                .build());

        // Step 2: Generate Questions Template
        List<QuestionsTemplateDTO> questionsTemplateDTOS = elementTemplateDTO.getQuestionsTemplateDTOS().stream().map(questionTemplate -> {
            if (questionsTemplateRepo.existsByTemplateNameAndElementTemplateId(questionTemplate.getTemplateName(), elementTemplate.getId())) {
                try {
                    elementTemplateRepo.delete(elementTemplate);
                    throw new InvalidArgumentException(massagesUtil.languageProcess("FormDataService.uploadFormData.InvalidArgumentException.QuestionsTemplate", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            }

            QuestionsTemplate questionsTemplate = questionsTemplateRepo.save(QuestionsTemplate.builder()
                    .templateName(questionTemplate.getTemplateName())
                    .templateNameHindi(questionTemplate.getTemplateNameHindi())
                    .elementTemplateId(elementTemplate.getId())
                    .templateDescription(questionTemplate.getTemplateDescription())
                    .templateDescriptionHindi(questionTemplate.getTemplateDescriptionHindi())
                    .active(true)
                    .questionsTemplateType(QuestionsTemplateType.valueOf(questionTemplate.getQuestionsTemplateType()))
                    .mandatory(questionTemplate.getMandatory())
                    .build());

            // Generate Questions
            List<QuestionDTO> questionDTOS = questionTemplate.getQuestions().stream().map(questionDTO -> {
                Questions questions = questionsRepo.save(Questions.builder()
                        .parentElementId(elementTemplate.getId())
                        .questionsTemplateId(questionsTemplate.getId())
                        .fieldType(FieldType.valueOf(questionDTO.getFieldType()))
                        .question(questionDTO.getQuestion())
                        .required(questionDTO.getRequired())
                        .formSuffix(FormSuffix.valueOf(questionDTO.getFormSuffix()))
                        .valueType(OptionType.getNotContains(questionDTO.getOptionType()))
                        .placeHolder(questionDTO.getPlaceHolder())
                        .questionHindi(questionDTO.getQuestionHindi())
                        .placeHolderHindi(questionDTO.getPlaceHolderHindi())
                        .singleRow(questionDTO.isSingleRow())
                        .active(true)
                        .action(questionDTO.isAction())
                        .questionIDs(questionDTO.getQuestionIDs())
                        // Reject "timestamp-like" or missing keys; derive a stable key from the question label.
                        .accessKey(deriveAccessKeyFromFields(questionDTO.getAccessKey(), questionDTO.getQuestion(), questionDTO.getPlaceHolder(), null))
                        .edit(questionDTO.isEdit())
                        .dynamicContentKey(questionDTO.getDynamicContentKey())
//                        .operation(ArithmeticOperation.valueOf(Objects.requireNonNullElse(questionDTO.getOperation(), ArithmeticOperation.NONE.name())))
                        .operation(ArithmeticOperation.fromSymbol(Objects.requireNonNullElse(questionDTO.getOperation(), ArithmeticOperation.NONE.name())))
                        .accessKeys(Objects.requireNonNullElse(questionDTO.getAccessKeys(), List.of()))
                        .build());

                // Generate Default Answers
                List<QuestionsAnswersDTO> questionAnswers = questionDTO.getQuestionsAnswersDTOS().stream().map(questionsAnswersDTO ->
                        modelMapper.map(questionsAnswersRepo.save(QuestionsAnswers.builder()
                                .answer(questionsAnswersDTO.getAnswer())
                                .answerHindi(questionsAnswersDTO.getAnswerHindi())
                                .questionId(questions.getId())
                                .active(true)
                                .notes(questionsAnswersDTO.getNotes())
                                .notesHindi(questionsAnswersDTO.getNotesHindi())
                                .build()), QuestionsAnswersDTO.class)).toList();

                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                return questionDTOResponse;
            }).toList();

            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionsTemplate, QuestionsTemplateDTO.class);
            normalizeAccessKeys(questionDTOS);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        return elementTemplateDTOResponse;
    }

    /**
     * getDynamicFormById
     * <p>
     * Retrieves a dynamic form by its ID.
     * <p>
     * Logic:
     * - Fetches the element template by its ID.
     * - Retrieves associated question templates and their questions.
     * - Maps the data into DTOs and returns the dynamic form.
     *
     * @param elementTemplateId the ID of the element template to retrieve
     * @return the dynamic form as an `ElementTemplateDTO`
     * @throws EntityNotFoundException if the element template is not found
     */
    public ElementTemplateDTO getDynamicFormById(Long elementTemplateId) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Step 1: Generate Element Template
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null)));

        // Step 2: Get All Questions Template
        List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplate.getId()).stream().map(questionTemplate -> {
            // Get All Questions
            List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionTemplate.getId()).stream().map(questions -> {
                // Get All Default Answers
                List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                questionDTOResponse.setFormSuffix(questions.getFormSuffix().getValue());
                questionDTOResponse.setOptionType(questions.getValueType().name());
                questionDTOResponse.setQuestionsAnswersDTOS(
                        questionAnswers.stream().peek(questionsAnswersDTO -> {
                            questionsAnswersDTO.setAnswer(LanguageDetect.getFieldValue(questionsAnswersDTO, "answer"));
                            questionsAnswersDTO.setNotes(LanguageDetect.getFieldValue(questionsAnswersDTO, "notes"));
                        }).toList()
                );
                questionDTOResponse.setQuestion(LanguageDetect.getFieldValue(questions, "question"));
                questionDTOResponse.setPlaceHolder(LanguageDetect.getFieldValue(questions, "placeHolder"));
                if (StringUtils.hasLength(questions.getDynamicContentKey()))
                    questionDTOResponse.setQuestionsAnswersDTOS(this.getDynamicValues(questions.getDynamicContentKey()));
                if (questions.getFieldType().equals(FieldType.BUTTON))
                    questionDTOResponse.setDynamicContentValue(baseUrl + "/api/v1/mill-mitra/form/get-template?id=" + questionTemplate.getId());
                questionDTOResponse.setQuestion(LanguageDetect.getFieldValue(questions, "question"));
                questionDTOResponse.setPlaceHolder(LanguageDetect.getFieldValue(questions, "placeHolder"));
                questionDTOResponse.setOperation(questions.getOperation().getValue());
                questionDTOResponse.setAccessKeys(questions.getAccessKeys());
                return questionDTOResponse;
            }).toList();
            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionTemplate, QuestionsTemplateDTO.class);
            normalizeAccessKeys(questionDTOS);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            questionsTemplateResponseDTO.setTemplateDescription(LanguageDetect.getFieldValue(questionTemplate, "templateDescription"));
            questionsTemplateResponseDTO.setTemplateName(LanguageDetect.getFieldValue(questionTemplate, "templateName"));
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        elementTemplateDTOResponse.setFormNameHindi(LanguageDetect.getFieldValue(elementTemplate, "formName"));
        return elementTemplateDTOResponse;
    }

    /**
     * getDynamicFormByElementType
     * <p>
     * Retrieves a dynamic form by its element type.
     * <p>
     * Logic:
     * - Fetches the active element template for the given element type.
     * - Retrieves associated question templates and their questions.
     * - Maps the data into DTOs and returns the dynamic form.
     *
     * @param elementType the type of the element template to retrieve
     * @return the dynamic form as an `ElementTemplateDTO`
     * @throws EntityNotFoundException  if no active element template is found
     * @throws InvalidArgumentException if the provided element type is invalid
     */
    public ElementTemplateDTO getDynamicFormByElementType(ElementType elementType) throws EntityNotFoundException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Step 1: Generate Element Template
        List<ElementTemplate> elementTemplateList = elementTemplateRepo.findAllByElementTypeAndActiveTrue(elementType);
        ElementTemplate elementTemplate;
        if (elementTemplateList.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null));
        } else {
            elementTemplate = elementTemplateList.get(0);
        }

        // Step 2: Get All Questions Template
        List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplate.getId()).stream().map(questionTemplate -> {
            // Get All Questions
            List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionTemplate.getId()).stream().map(questions -> {
                // Get All Default Answers
                List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                questionDTOResponse.setFormSuffix(questions.getFormSuffix().getValue());
                questionDTOResponse.setOptionType(questions.getValueType().name());
                questionDTOResponse.setQuestionsAnswersDTOS(
                        questionAnswers.stream().peek(questionsAnswersDTO -> {
                            questionsAnswersDTO.setAnswer(LanguageDetect.getFieldValue(questionsAnswersDTO, "answer"));
                            questionsAnswersDTO.setNotes(LanguageDetect.getFieldValue(questionsAnswersDTO, "notes"));
                        }).toList()
                );
                if (StringUtils.hasLength(questions.getDynamicContentKey()))
                    questionDTOResponse.setQuestionsAnswersDTOS(this.getDynamicValues(questions.getDynamicContentKey()));
                if (questions.getFieldType().equals(FieldType.BUTTON))
                    questionDTOResponse.setDynamicContentValue(baseUrl + "/api/v1/mill-mitra/form/get-template?id=" + questionTemplate.getId());
                questionDTOResponse.setQuestion(LanguageDetect.getFieldValue(questions, "question"));
                questionDTOResponse.setPlaceHolder(LanguageDetect.getFieldValue(questions, "placeHolder"));
                questionDTOResponse.setOperation(questions.getOperation().getValue());
                questionDTOResponse.setAccessKeys(questions.getAccessKeys());
                return questionDTOResponse;
            }).toList();
            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionTemplate, QuestionsTemplateDTO.class);
            normalizeAccessKeys(questionDTOS);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            questionsTemplateResponseDTO.setTemplateDescription(LanguageDetect.getFieldValue(questionTemplate, "templateDescription"));
            questionsTemplateResponseDTO.setTemplateName(LanguageDetect.getFieldValue(questionTemplate, "templateName"));
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        elementTemplateDTOResponse.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
        return elementTemplateDTOResponse;
    }

    /**
     * getAllFormElement
     * <p>
     * Retrieves all form elements.
     * <p>
     * Logic:
     * - Fetches all element templates from the repository.
     * - Maps each element template to its corresponding DTO.
     * - Returns the list of mapped DTOs.
     *
     * @return a list of `ElementTemplateDTO` representing all form elements
     */
    public List<ElementTemplateDTO> getAllFormElement() {
        return elementTemplateRepo.findAll().stream().map(elementTemplate -> {
            ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
            elementTemplateDTO.setElementType(elementTemplate.getElementType().name());
            elementTemplateDTO.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
            return elementTemplateDTO;
        }).toList();
    }

    /**
     * getTemplate
     * <p>
     * Retrieves a specific question template by its ID.
     * <p>
     * Logic:
     * - Fetches the question template and its associated element template.
     * - Retrieves all questions and their default answers for the template.
     * - Maps the data into DTOs and returns the question template.
     *
     * @param id the ID of the question template to retrieve
     * @return the question template as a `QuestionsTemplateDTO`
     * @throws AppException if the template is not found
     */
    public QuestionsTemplateDTO getTemplate(Long id) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        QuestionsTemplate questionsTemplate = questionsTemplateRepo.findById(id).orElseThrow(() -> new AppException("Template not found"));
        ElementTemplate elementTemplate = elementTemplateRepo.findById(questionsTemplate.getElementTemplateId()).orElse(ElementTemplate.builder().build());
        // Get All Questions
        List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionsTemplate.getId()).stream().map(questions -> {
            // Get All Default Answers
            List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
            QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
            ensureAccessKey(questions, questionDTOResponse);
            questionDTOResponse.setFormSuffix(questions.getFormSuffix().getValue());
            questionDTOResponse.setOptionType(questions.getValueType().name());
            questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
            questionDTOResponse.setQuestion(LanguageDetect.getFieldValue(questions, "question"));
            questionDTOResponse.setPlaceHolder(LanguageDetect.getFieldValue(questions, "placeHolder"));
            if (StringUtils.hasLength(questions.getDynamicContentKey()))
                questionDTOResponse.setQuestionsAnswersDTOS(this.getDynamicValues(questions.getDynamicContentKey()));
            if (questions.getFieldType().equals(FieldType.BUTTON))
                questionDTOResponse.setDynamicContentValue(baseUrl + "/api/v1/mill-mitra/form/get-template?id=" + questionsTemplate.getId());
            return questionDTOResponse;
        }).toList();
        QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionsTemplate, QuestionsTemplateDTO.class);
        normalizeAccessKeys(questionDTOS);
        questionsTemplateResponseDTO.setQuestions(questionDTOS);
        return questionsTemplateResponseDTO;
    }

    /**
     * updateDynamicForm
     * <p>
     * Updates an existing dynamic form or creates a new version if required.
     * <p>
     * Logic:
     * - Validates if the element template exists.
     * - Calculates a new version if not provided.
     * - Creates a new version if the version changes.
     * - Updates existing templates, questions, and answers if the version remains the same.
     *
     * @param elementTemplateDTO the DTO containing details of the element template to be updated
     * @return the updated or newly created element template as a DTO
     * @throws EntityNotFoundException  if the element template is not found
     * @throws InvalidArgumentException if validation fails
     */
    @Transactional
    public ElementTemplateDTO updateDynamicForm(ElementTemplateDTO elementTemplateDTO) throws EntityNotFoundException, InvalidArgumentException {
        ElementTemplateDTO responseDto;

        // Validate ElementTemplate exists
        List<ElementTemplate> elementTemplateList = elementTemplateRepo.findAllByElementTypeOrderByIdDesc(ElementType.valueOf(elementTemplateDTO.getElementType()));

        if (elementTemplateList.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null));
        }

        ElementTemplate elementTemplate = elementTemplateList.get(0);

        // Calculate a new version if not provided
        String newVersion = calculateNextVersion(elementTemplate.getVersion());
        elementTemplateDTO.setVersion(newVersion);

        // Check for version update
        if (!elementTemplate.getVersion().equals(newVersion)) {
            elementTemplateDTO.setParentVersion(elementTemplate.getVersion());
            responseDto = createDynamicForm(elementTemplateDTO);
            elementTemplate.setActive(false);
            elementTemplateRepo.save(elementTemplate);
            return responseDto;
        }

        // Update existing templates
        List<QuestionsTemplateDTO> questionsTemplateDTOS = elementTemplateDTO.getQuestionsTemplateDTOS().stream().map(questionTemplate -> {
            QuestionsTemplate questionsTemplate = questionsTemplateRepo.findById(questionTemplate.getId()).orElse(QuestionsTemplate.builder().elementTemplateId(elementTemplate.getId()).build());

            questionsTemplate.setTemplateName(questionTemplate.getTemplateName());
            questionsTemplate.setTemplateNameHindi(questionTemplate.getTemplateNameHindi());
            questionsTemplate.setTemplateDescription(questionTemplate.getTemplateDescription());
            questionsTemplate.setTemplateDescriptionHindi(questionTemplate.getTemplateDescriptionHindi());
            questionsTemplate.setActive(questionTemplate.getActive());
            questionsTemplate.setQuestionsTemplateType(QuestionsTemplateType.valueOf(questionTemplate.getQuestionsTemplateType()));
            questionsTemplate.setMandatory(questionTemplate.getMandatory());

            QuestionsTemplate finalQuestionsTemplate = questionsTemplateRepo.save(questionsTemplate);

            // Update questions
            List<QuestionDTO> questionDTOS = questionTemplate.getQuestions().stream().map(questionDTO -> {
                Questions questions = questionsRepo.findById(questionDTO.getId()).orElse(Questions.builder().parentElementId(elementTemplate.getId()).questionsTemplateId(finalQuestionsTemplate.getId()).build());

                questions.setFieldType(FieldType.valueOf(questionDTO.getFieldType()));
                questions.setQuestion(questionDTO.getQuestion());
                questions.setQuestionHindi(questionDTO.getQuestionHindi());
                questions.setRequired(questionDTO.getRequired());
                questions.setActive(questionDTO.getActive());
                questions.setFormSuffix(FormSuffix.valueOf(questionDTO.getFormSuffix()));
                questions.setValueType(OptionType.getNotContains(questionDTO.getOptionType()));
                questions.setPlaceHolder(questionDTO.getPlaceHolder());
                questions.setPlaceHolderHindi(questionDTO.getPlaceHolderHindi());
                questions.setAction(questionDTO.isAction());
                questions.setQuestionIDs(questionDTO.getQuestionIDs());
                questions.setSingleRow(questionDTO.isSingleRow());
                questions.setAccessKey(deriveAccessKeyFromFields(questionDTO.getAccessKey(), questionDTO.getQuestion(), questionDTO.getPlaceHolder(), questions.getId()));
                questions.setEdit(questionDTO.isEdit());
                PartialUpdateUtil.updateIfNotNull(questionDTO.getDynamicContentKey(), questions::setDynamicContentKey);

                Questions finalQuestions = questionsRepo.save(questions);

                // Update answers
                List<QuestionsAnswersDTO> questionAnswers = questionDTO.getQuestionsAnswersDTOS().stream().map(questionsAnswersDTO -> {
                    QuestionsAnswers questionsAnswers = questionsAnswersRepo.findById(questionsAnswersDTO.getId()).orElse(QuestionsAnswers.builder().questionId(finalQuestions.getId()).build());

                    questionsAnswers.setAnswer(questionsAnswersDTO.getAnswer());
                    questionsAnswers.setAnswerHindi(questionsAnswersDTO.getAnswerHindi());
                    questionsAnswers.setActive(questionsAnswersDTO.getActive());
                    questionsAnswers.setNotes(questionsAnswersDTO.getNotes());
                    questionsAnswers.setNotesHindi(questionsAnswersDTO.getNotesHindi());

                    return modelMapper.map(questionsAnswersRepo.save(questionsAnswers), QuestionsAnswersDTO.class);
                }).toList();

                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                return questionDTOResponse;
            }).toList();

            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionsTemplate, QuestionsTemplateDTO.class);
            normalizeAccessKeys(questionDTOS);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        responseDto = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        responseDto.setElementType(elementTemplate.getElementType().name());
        responseDto.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        return responseDto;
    }

    /**
     * collectFormWithAnswer
     * <p>
     * Collects a form along with user answers based on the provided element template ID and answer mapping ID.
     * <p>
     * Logic:
     * - Fetches the element template and user answers for the given IDs.
     * - Maps the element template and associated questions into DTOs.
     * - Aggregates user answers into the corresponding questions.
     * - Returns the form with answers as a DTO.
     *
     * @param elementTemplateId the ID of the element template to retrieve
     * @param answerMappingId   the ID of the answer mapping to retrieve user answers
     * @return the form with answers as an `ElementTemplateDTO`
     * @throws EntityNotFoundException if the element template is not found
     */
    public ElementTemplateDTO collectFormWithAnswer(Long elementTemplateId, Long answerMappingId) throws EntityNotFoundException {
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null)));

        List<UserAnswers> userAnswers = userAnswersRepo.findAllByAnswerMappingIdAndElementId(answerMappingId, elementTemplateId);

        ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);

        List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplateId).stream().map(questionTemplate -> {
            List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplateId, questionTemplate.getId()).stream().map(questions -> {
                Map<Long, List<UserAnswers>> userAnswersMap = new HashMap<>();
                userAnswers.forEach(answer -> userAnswersMap.computeIfAbsent(answer.getQuestionId(), k -> new ArrayList<>()).add(answer));

                List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> {
                    QuestionsAnswersDTO questionsAnswersDTO = modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class);
                    if (userAnswersMap.containsKey(questionsAnswers.getQuestionId())) {
                        List<UserAnswers> matchingAnswers = userAnswersMap.get(questionsAnswers.getQuestionId());
                        StringBuilder aggregatedAnswers = new StringBuilder();
                        matchingAnswers.forEach(userAnswer -> aggregatedAnswers.append(userAnswer.getAnswer()).append("; "));
                        questionsAnswersDTO.setAnswer(aggregatedAnswers.toString().trim());

                    }
                    return questionsAnswersDTO;
                }).toList();
                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                userAnswersMap.getOrDefault(questions.getId(), List.of()).forEach(userAnswer -> {
                    questionDTOResponse.setUserAnswer(userAnswer.getAnswer());
                });
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                return questionDTOResponse;
            }).toList();
            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionTemplate, QuestionsTemplateDTO.class);
            questionsTemplateResponseDTO.setQuestions(
                    questionDTOS.stream().peek(questionDTO -> {
                        questionDTO.setQuestion(LanguageDetect.getFieldValue(questionDTO, "question"));
                        questionDTO.setPlaceHolder(LanguageDetect.getFieldValue(questionDTO, "placeHolder"));
                    }).toList()
            );
            questionsTemplateResponseDTO.setTemplateName(LanguageDetect.getFieldValue(questionTemplate, "templateName"));
            questionsTemplateResponseDTO.setTemplateDescription(LanguageDetect.getFieldValue(questionTemplate, "templateDescription"));
            return questionsTemplateResponseDTO;
        }).toList();

        Map<Long, List<QuestionsTemplateDTO>> groupedTemplates = new HashMap<>();
        for (QuestionsTemplateDTO templateDTO : questionsTemplateDTOS) {
            groupedTemplates.computeIfAbsent(templateDTO.getId(), k -> new ArrayList<>()).add(templateDTO);
        }

        elementTemplateDTO.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        elementTemplateDTO.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
        return elementTemplateDTO;
    }

    /**
     * collectQCAnswer
     * <p>
     * Collects a QC form along with user answers based on the provided element template ID and answer mapping ID.
     * <p>
     * Logic:
     * - Fetches the element template and user answers for the given IDs.
     * - Maps the element template and associated questions into DTOs.
     * - Aggregates user answers into the corresponding questions.
     * - Returns the form with answers as a DTO.
     *
     * @param elementTemplateId the ID of the element template to retrieve
     * @param answerMappingId   the ID of the answer mapping to retrieve user answers
     * @return the form with answers as an `ElementTemplateDTO`
     * @throws EntityNotFoundException if the element template is not found
     */
    public ElementTemplateDTO collectQCAnswer(Long elementTemplateId, Long answerMappingId) throws EntityNotFoundException {
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null)));

        List<UserAnswers> userAnswers = userAnswersRepo.findAllByAnswerMappingIdAndElementId(answerMappingId, elementTemplateId);

        ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplate.getId()).stream().map(questionTemplate -> {
            List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionTemplate.getId()).stream().map(questions -> {
                List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers ->
                {
                    QuestionsAnswersDTO response = modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class);
                    response.setAnswer(LanguageDetect.getFieldValue(questionsAnswers, "answer"));
                    response.setNotes(LanguageDetect.getFieldValue(questionsAnswers, "notes"));
                    return response;
                }).toList();
                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                ensureAccessKey(questions, questionDTOResponse);
                questionDTOResponse.setFormSuffix(questions.getFormSuffix().getValue());
                questionDTOResponse.setOptionType(questions.getValueType().name());
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);

                questionDTOResponse.setUserAnswer(popUserAnswer(userAnswers, questions.getId()).getAnswer());
                questionDTOResponse.setQuestion(LanguageDetect.getFieldValue(questions, "question"));
                questionDTOResponse.setPlaceHolderHindi(LanguageDetect.getFieldValue(questions, "placeHolder"));
                return questionDTOResponse;
            }).toList();
            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionTemplate, QuestionsTemplateDTO.class);
            questionsTemplateResponseDTO.setTemplateDescriptionHindi(LanguageDetect.getFieldValue(questionTemplate, "templateDescription"));
            questionsTemplateResponseDTO.setTemplateNameHindi(LanguageDetect.getFieldValue(questionTemplate, "templateName"));
            normalizeAccessKeys(questionDTOS);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        elementTemplateDTO.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
        return elementTemplateDTOResponse;
    }

    /**
     * saveUserAnswerForQC
     * <p>
     * Saves user answers for a QC form.
     * <p>
     * Logic:
     * - Iterates through the provided user answers.
     * - Sets the answer mapping ID and element ID for each answer.
     * - If the answer contains a value, checks for arithmetic operations and calculates the result if necessary.
     * - Saves all user answers to the repository.
     *
     * @param userAnswer      the list of user answers to save
     * @param answerMappingId the ID of the answer mapping
     * @param elementId       the ID of the element
     * @return the list of saved user answers as `UserAnswerDTO`
     */
    @Transactional
    public List<UserAnswerDTO> saveUserAnswerForQC(List<UserAnswerDTO> userAnswer, Long answerMappingId, Long elementId) {
        userAnswersRepo.saveAll(userAnswer.stream().peek(answer -> {
            answer.setAnswerMappingId(answerMappingId);
            answer.setElementId(elementId);
            if (StringUtils.hasLength(answer.getAnswer())) {
                Questions questions = questionsRepo.findById(answer.getQuestionId()).orElse(null);
                if (questions != null && questions.getOperation() != ArithmeticOperation.NONE) {
                    answer.setAnswer(calculateAnswerSum(questions, userAnswer).toString());
                }
            }
        }).map(answer -> modelMapper.map(answer, UserAnswers.class)).toList());

        return userAnswer;
    }

    @Transactional
    public List<UserAnswerDTO> replaceUserAnswerForQC(List<UserAnswerDTO> userAnswer, Long answerMappingId, Long elementId) {
        List<UserAnswers> existingAnswers = userAnswersRepo.findAllByAnswerMappingIdAndElementId(answerMappingId, elementId);
        if (!existingAnswers.isEmpty()) {
            userAnswersRepo.deleteAll(existingAnswers);
        }
        return saveUserAnswerForQC(userAnswer, answerMappingId, elementId);
    }

    /**
     * calculateAnswerSum
     * <p>
     * Calculates the sum, subtraction, or multiplication of values based on the operation defined in the question.
     * <p>
     * Logic:
     * - Iterates through the access keys of the question.
     * - Retrieves the corresponding values from the user answers.
     * - Performs the arithmetic operation (addition, subtraction, or multiplication) on the values.
     *
     * @param questions      the question containing the operation and access keys
     * @param userAnswerList the list of user answers to retrieve values from
     * @return the calculated result as a `BigDecimal`
     */
    private BigDecimal calculateAnswerSum(Questions questions, List<UserAnswerDTO> userAnswerList) {
        List<BigDecimal> values = new ArrayList<>();
        for (String accessKey : questions.getAccessKeys()) {
            DeclareFieldValue declareFieldValue = getClaimFieldValue(accessKey, userAnswerList);
            values.add(declareFieldValue.value());
        }

        return values.stream().reduce(BigDecimal.ZERO, questions.getOperation() == ArithmeticOperation.MULTIPLICATION ? BigDecimal::multiply :
                questions.getOperation() == ArithmeticOperation.SUBTRACTION ? BigDecimal::subtract : BigDecimal::add);

    }

    /**
     * getClaimFieldValue
     * <p>
     * Retrieves the value associated with a specific access key from the user answers.
     * <p>
     * Logic:
     * - Iterates through the user answers to find a matching access key.
     * - Parses the answer value into a `BigDecimal` and associates it with the form suffix.
     * - Returns a default value if no match is found or parsing fails.
     *
     * @param accessKey      the access key to search for
     * @param userAnswerList the list of user answers to search in
     * @return a `DeclareFieldValue` containing the value and form suffix
     */
    private DeclareFieldValue getClaimFieldValue(String accessKey, List<UserAnswerDTO> userAnswerList) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
                try {
                    Questions question = questionsRepo.findById(userAnswer.getQuestionId()).orElse(Questions.builder().formSuffix(FormSuffix.NONE).build());
                    return new DeclareFieldValue(new BigDecimal(userAnswer.getAnswer()), question.getFormSuffix());
                } catch (NumberFormatException e) {
                    log.error("Error while parsing claim amount", e);
                }
            }
        }
        return new DeclareFieldValue(BigDecimal.ZERO, FormSuffix.NONE);
    }

    /**
     * calculateNextVersion
     * <p>
     * Calculates the next version number based on the current version.
     * <p>
     * Logic:
     * - Splits the current version into major, minor, and patch components.
     * - Increments the patch number and resets it if it reaches 10.
     * - Increments the minor number and resets it if it reaches 10.
     * - Increments the major number if necessary.
     *
     * @param currentVersion the current version string
     * @return the next version string
     */
    private String calculateNextVersion(String currentVersion) {
        String[] parts = currentVersion.split("\\.");
        int major = Integer.parseInt(parts[0]);
        int minor = Integer.parseInt(parts[1]);
        int patch = Integer.parseInt(parts[2]);

        patch++;
        if (patch >= 10) {
            patch = 0;
            minor++;
        }
        if (minor >= 10) {
            minor = 0;
            major++;
        }

        return String.format("%d.%d.%d", major, minor, patch);
    }

    /**
     * popUserAnswer
     * <p>
     * Pops a user answer from the list based on the question ID.
     * <p>
     * Logic:
     * - Searches for a matching user answer in the list.
     * - Removes the matching answer from the list and returns it.
     *
     * @param userAnswers the list of user answers to search in
     * @param questionId  the ID of the question to match
     * @return the popped user answer as `UserAnswers`
     */
    private UserAnswers popUserAnswer(List<UserAnswers> userAnswers, Long questionId) {
        Optional<UserAnswers> matchingAnswer = userAnswers.stream().filter(userAnswer -> userAnswer.getQuestionId().equals(questionId)).findFirst();

        if (matchingAnswer.isPresent()) {
            UserAnswers userAnswer = matchingAnswer.get();
            userAnswers.remove(userAnswer);
            return userAnswer;
        }
        return UserAnswers.builder().build();
    }

    /**
     * getDynamicValues
     * <p>
     * Retrieves dynamic values based on the provided dynamic content key.
     * <p>
     * Logic:
     * - Checks if the dynamic content key is valid.
     * - Fetches parties or products based on the key and maps them into DTOs.
     *
     * @param dynamicContentKey the key to retrieve dynamic values
     * @return a list of `QuestionsAnswersDTO` containing the dynamic values
     */
    private List<QuestionsAnswersDTO> getDynamicValues(String dynamicContentKey) {
        if (StringUtils.hasLength(dynamicContentKey)) {
            if (dynamicContentKey.equalsIgnoreCase("partyDetails")) {
                List<QuestionsAnswersDTO> parties = new ArrayList<>();
                partyRepo.findAllByBlockFalseAndSalesSupplierTrue().forEach(entity -> {
                    QuestionsAnswersDTO party = QuestionsAnswersDTO.builder()
                            .notes("s/p/" + entity.getId().toString())
                            .answer(LanguageDetect.getFieldValue(entity, "name"))
                            .build();
                    party.setId(entity.getId());
                    parties.add(party);
                });
                brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalseAndDeletedFalse().forEach(entity -> {
                    QuestionsAnswersDTO party = QuestionsAnswersDTO.builder()
                            .notes("s/b/" + entity.getId().toString())
                            .answer(LanguageDetect.getFieldValue(entity, "name"))
                            .build();
                    party.setId(entity.getId());
                    parties.add(party);
                });
                return parties;
            } else if (dynamicContentKey.equalsIgnoreCase("product")) {
                QuestionsAnswersDTO product1 = QuestionsAnswersDTO.builder()
                        .notes("")
                        .answer("product 1")
                        .build();
                product1.setId(1L);
                QuestionsAnswersDTO product2 = QuestionsAnswersDTO.builder()
                        .notes("")
                        .answer("product 2")
                        .build();
                product2.setId(2L);
                return List.of(product1, product2);
            }
            return List.of();
        }
        return List.of();
    }

    private void ensureAccessKey(Questions questions, QuestionDTO questionDTO) {
        if (questionDTO == null) {
            return;
        }
        questionDTO.setAccessKey(deriveAccessKeyFromFields(
                questionDTO.getAccessKey(),
                questions != null ? questions.getQuestion() : questionDTO.getQuestion(),
                questions != null ? questions.getPlaceHolder() : questionDTO.getPlaceHolder(),
                questions != null ? questions.getId() : questionDTO.getId()
        ));
    }

    private String deriveAccessKey(Questions questions) {
        if (questions == null) {
            return UUID.randomUUID().toString();
        }

        // Prefer the persisted accessKey (if it exists), but normalize it in case it contains spaces/symbols.
        String candidate = toCamelCaseKey(questions.getAccessKey());
        if (StringUtils.hasText(candidate)) {
            return candidate;
        }

        // Fall back to a stable key derived from the question label.
        candidate = toCamelCaseKey(questions.getQuestion());
        if (StringUtils.hasText(candidate)) {
            return candidate;
        }

        candidate = toCamelCaseKey(questions.getPlaceHolder());
        if (StringUtils.hasText(candidate)) {
            return candidate;
        }

        return questions.getId() != null ? ("q" + questions.getId()) : UUID.randomUUID().toString();
    }

    private String deriveAccessKeyFromFields(String rawAccessKey, String question, String placeHolder, Long id) {
        String candidate = toCamelCaseKey(rawAccessKey);
        if (StringUtils.hasText(candidate) && !isBadAccessKey(candidate)) {
            return candidate;
        }

        candidate = toCamelCaseKey(question);
        if (StringUtils.hasText(candidate)) {
            return candidate;
        }

        candidate = toCamelCaseKey(placeHolder);
        if (StringUtils.hasText(candidate)) {
            return candidate;
        }

        return id != null ? ("q" + id) : UUID.randomUUID().toString();
    }

    private boolean isBadAccessKey(String candidate) {
        if (!StringUtils.hasText(candidate)) {
            return true;
        }
        // Reject timestamp-like numeric keys (common in some clients) because they collide frequently.
        return candidate.matches("\\d{6,}");
    }

    private void normalizeAccessKeys(List<QuestionDTO> questions) {
        if (questions == null || questions.isEmpty()) {
            return;
        }

        Set<String> used = new HashSet<>();
        int fallbackIndex = 0;
        for (QuestionDTO q : questions) {
            if (q == null) {
                continue;
            }

            String key = deriveAccessKeyFromFields(q.getAccessKey(), q.getQuestion(), q.getPlaceHolder(), q.getId());
            while (used.contains(key)) {
                fallbackIndex++;
                String suffix = q.getId() != null ? String.valueOf(q.getId()) : String.valueOf(fallbackIndex);
                key = key + "_" + suffix;
            }
            q.setAccessKey(key);
            used.add(key);
        }
    }

    private String toCamelCaseKey(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }

        List<String> tokens = new ArrayList<>();
        var matcher = ACCESS_KEY_TOKEN.matcher(raw.trim());
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        if (tokens.isEmpty()) {
            return null;
        }

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.isEmpty()) continue;
            String lower = token.toLowerCase(Locale.ROOT);
            if (i == 0) {
                out.append(lower);
            } else {
                out.append(Character.toUpperCase(lower.charAt(0)));
                if (lower.length() > 1) out.append(lower.substring(1));
            }
        }
        return out.length() == 0 ? null : out.toString();
    }
}
