/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
public class FormDataService {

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
                        .accessKey(questionDTO.getAccessKey())
                        .edit(questionDTO.isEdit())
                        .dynamicContentKey(questionDTO.getDynamicContentKey())
                        .operation(ArithmeticOperation.valueOf(Objects.requireNonNullElse(questionDTO.getOperation(), ArithmeticOperation.NONE.name())))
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
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                return questionDTOResponse;
            }).toList();

            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionsTemplate, QuestionsTemplateDTO.class);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        return elementTemplateDTOResponse;
    }

    public ElementTemplateDTO getDynamicFormById(Long elementTemplateId) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Step 1: Generate Element Template
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("FormDataService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        // Step 2: Get All Questions Template
        List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplate.getId()).stream().map(questionTemplate -> {
            // Get All Questions
            List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionTemplate.getId()).stream().map(questions -> {
                // Get All Default Answers
                List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
                QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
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

    public List<ElementTemplateDTO> getAllFormElement() {
        return elementTemplateRepo.findAll().stream().map(elementTemplate -> {
            ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
            elementTemplateDTO.setElementType(elementTemplate.getElementType().name());
            elementTemplateDTO.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
            return elementTemplateDTO;
        }).toList();
    }

    public QuestionsTemplateDTO getTemplate(Long id) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        QuestionsTemplate questionsTemplate = questionsTemplateRepo.findById(id).orElseThrow(() -> new AppException("Template not found"));
        ElementTemplate elementTemplate = elementTemplateRepo.findById(questionsTemplate.getElementTemplateId()).orElse(ElementTemplate.builder().build());
        // Get All Questions
        List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionsTemplate.getId()).stream().map(questions -> {
            // Get All Default Answers
            List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
            QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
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
        questionsTemplateResponseDTO.setQuestions(questionDTOS);
        return questionsTemplateResponseDTO;
    }

    //TODO: CREATE A NEW CONTROLLER FOR THIS METHOD (/get/all/fullTemplate)
    public List<ElementTemplateDTO> getAllFormElementWithFullTemplate() {
        return elementTemplateRepo.findAll().stream().map(elementTemplate -> {
            List<QuestionsTemplateDTO> questionsTemplateDTOS = questionsTemplateRepo.findAllByElementTemplateId(elementTemplate.getId()).stream().map(questionTemplate -> {
                List<QuestionDTO> questionDTOS = questionsRepo.findAllByParentElementIdAndQuestionsTemplateId(elementTemplate.getId(), questionTemplate.getId()).stream().map(questions -> {
                    List<QuestionsAnswersDTO> questionAnswers = questionsAnswersRepo.findAllByQuestionId(questions.getId()).stream().map(questionsAnswers -> modelMapper.map(questionsAnswers, QuestionsAnswersDTO.class)).toList();
                    QuestionDTO questionDTOResponse = modelMapper.map(questions, QuestionDTO.class);
                    questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                    return questionDTOResponse;
                }).toList();
                QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionTemplate, QuestionsTemplateDTO.class);
                questionsTemplateResponseDTO.setQuestions(questionDTOS);
                return questionsTemplateResponseDTO;
            }).toList();

            ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
            elementTemplateDTO.setElementType(elementTemplate.getElementType().name());
            elementTemplateDTO.setQuestionsTemplateDTOS(questionsTemplateDTOS);
            return elementTemplateDTO;
        }).toList();
    }

    //TODO: CREATE A NEW CONTROLLER FOR THIS METHOD (/get/active)
    public List<ElementTemplateDTO> getElementWhichAreActive() {
        return elementTemplateRepo.findAllByActive(true).stream().map(elementTemplate -> {
            ElementTemplateDTO elementTemplateDTO = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
            elementTemplateDTO.setElementType(elementTemplate.getElementType().name());
            return elementTemplateDTO;
        }).toList();
    }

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
                questions.setAccessKey(questionDTO.getAccessKey());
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
                questionDTOResponse.setQuestionsAnswersDTOS(questionAnswers);
                return questionDTOResponse;
            }).toList();

            QuestionsTemplateDTO questionsTemplateResponseDTO = modelMapper.map(questionsTemplate, QuestionsTemplateDTO.class);
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        responseDto = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        responseDto.setElementType(elementTemplate.getElementType().name());
        responseDto.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        return responseDto;
    }

    public ElementTemplateDTO collectFormWithAnswer(Long elementTemplateId, Long answerMappingId) throws EntityNotFoundException {
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> new EntityNotFoundException("Element template not found"));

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

    public ElementTemplateDTO collectQCAnswer(Long elementTemplateId, Long answerMappingId) throws EntityNotFoundException {
        ElementTemplate elementTemplate = elementTemplateRepo.findById(elementTemplateId).orElseThrow(() -> new EntityNotFoundException("Element template not found"));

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
            questionsTemplateResponseDTO.setQuestions(questionDTOS);
            return questionsTemplateResponseDTO;
        }).toList();

        ElementTemplateDTO elementTemplateDTOResponse = modelMapper.map(elementTemplate, ElementTemplateDTO.class);
        elementTemplateDTOResponse.setElementType(elementTemplate.getElementType().name()); // Explicit conversion to String cause modelmapper map wrong value
        elementTemplateDTOResponse.setQuestionsTemplateDTOS(questionsTemplateDTOS);
        elementTemplateDTO.setFormName(LanguageDetect.getFieldValue(elementTemplate, "formName"));
        return elementTemplateDTOResponse;
    }

    @Transactional
    public List<UserAnswerDTO> saveUserAnswerForQC(List<UserAnswerDTO> userAnswer, Long answerMappingId, Long elementId) {
        userAnswersRepo.saveAll(userAnswer.stream().peek(answer -> {
            answer.setAnswerMappingId(answerMappingId);
            answer.setElementId(elementId);
//            answer.setAnswer(answer.isAction() ? calculateAnswerSum(answer.getQuestionIDs()).toString() : answer.getAnswer());
        }).map(answer -> modelMapper.map(answer, UserAnswers.class)).toList());

        return userAnswer;
    }

    private BigDecimal calculateAnswerSum(List<Long> questionIds) {
        List<UserAnswers> userAnswers = userAnswersRepo.findAllByQuestionIdIn(questionIds);

        return userAnswers.stream().map(UserAnswers::getAnswer).filter(answer -> answer != null && !answer.isEmpty()).map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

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

    private UserAnswers popUserAnswer(List<UserAnswers> userAnswers, Long questionId) {
        Optional<UserAnswers> matchingAnswer = userAnswers.stream().filter(userAnswer -> userAnswer.getQuestionId().equals(questionId)).findFirst();

        if (matchingAnswer.isPresent()) {
            UserAnswers userAnswer = matchingAnswer.get();
            userAnswers.remove(userAnswer);
            return userAnswer;
        }
        return UserAnswers.builder().build();
    }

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
}
