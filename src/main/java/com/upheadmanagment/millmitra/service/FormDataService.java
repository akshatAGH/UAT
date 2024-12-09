/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.QuestionsRequestDTO;
import com.upheadmanagment.millmitra.dto.QuestionDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ElementType;
import com.upheadmanagment.millmitra.enums.FieldType;
import com.upheadmanagment.millmitra.enums.OptionType;
import com.upheadmanagment.millmitra.enums.QuestionsTemplateType;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.ArrayList;
import java.util.List;

@Service
public class FormDataService {

    @Autowired
    private ElementQuestionsTemplateMappingRepo elementQuestionsTemplateMappingRepo;

    @Autowired
    private QuestionsAnswersRepo questionsAnswersRepo;

    @Autowired
    private QuestionsRepo questionsRepo;

    @Autowired
    private QuestionsTemplateRepo questionsTemplateRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public QuestionsRequestDTO uploadFormData(QuestionsRequestDTO questionsRequestDTO) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        // Step 1: Validate input
        if (questionsRequestDTO == null || questionsRequestDTO.getQuestionAnswers() == null ) {
            throw new IllegalArgumentException(massagesUtil.languageProcess("formDataService.uploadFormData.illegalArgumentException.message", null));
        }

        // Step 2: Save the template mapping
        QuestionsTemplate templateMapping = new QuestionsTemplate();
        templateMapping.setTemplateName(questionsRequestDTO.getTemplateName());
        templateMapping.setTemplateDescription(questionsRequestDTO.getTemplateDescription());
        templateMapping.setQuestionsTemplateType(QuestionsTemplateType.valueOf(questionsRequestDTO.getQuestionsTemplateType()));
        templateMapping.setActive(questionsRequestDTO.getActive());
        templateMapping.setMandatory(questionsRequestDTO.getMandatory());
        templateMapping = questionsTemplateRepo.save(templateMapping);

        ElementQuestionsTemplateMapping elementQuestionsTemplateMapping = new ElementQuestionsTemplateMapping();
        elementQuestionsTemplateMapping.setElementId(questionsRequestDTO.getElementId());
        elementQuestionsTemplateMapping.setElementType(ElementType.valueOf(questionsRequestDTO.getElementType()));
        elementQuestionsTemplateMapping.setQuestionsTemplateId(templateMapping.getId());
        elementQuestionsTemplateMapping.setVersion(questionsRequestDTO.getVersion());
        elementQuestionsTemplateMapping.setParentVersion(questionsRequestDTO.getParentVersion());
        elementQuestionsTemplateMapping = elementQuestionsTemplateMappingRepo.save(elementQuestionsTemplateMapping);

        List<QuestionDTO> questionAnswers = questionsRequestDTO.getQuestionAnswers();
        for (QuestionDTO questionDTO : questionAnswers) {
            // Save question-answer entity
            Questions questions = new Questions();
            questions.setParentQuestionId(elementQuestionsTemplateMapping.getId());
            questions.setQuestionsTemplateId(templateMapping.getId());
            questions.setFieldType(FieldType.valueOf(questionDTO.getFieldType()));
            questions.setQuestion(questionDTO.getQuestion());
            questions.setRequired(questionDTO.getRequired());
            questions.setOptionType(OptionType.valueOf(questionDTO.getOptionType()));
            questions = questionsRepo.save(questions);

            // Optionally save user-specific answers (if needed)
            QuestionsAnswers questionsAnswers = new QuestionsAnswers();
            questionsAnswers.setAnswer(questionDTO.getAnswer());
            questionsAnswers.setQuestionId(questions.getId());
            questionsAnswers.setActive(true);
            questionsAnswers.setNotes(questionDTO.getNote());
            questionsAnswers = questionsAnswersRepo.save(questionsAnswers);
        }

        // Return the saved data back as confirmation (you can modify it to include saved IDs if needed)
        questionsRequestDTO.setId(elementQuestionsTemplateMapping.getId());
        return questionsRequestDTO;
    }

    public List<QuestionsRequestDTO> getFormData() {
        // Step 1: Fetch the data
        List<ElementQuestionsTemplateMapping> elementQuestionsTemplateMappings = elementQuestionsTemplateMappingRepo.findAll();

        // Step 2: Convert to DTO
        List<QuestionsRequestDTO> questionsRequestDTOs = new ArrayList<>();
        for (ElementQuestionsTemplateMapping elementQuestionsTemplateMapping : elementQuestionsTemplateMappings) {
            QuestionsTemplate questionsTemplate = questionsTemplateRepo.findById(elementQuestionsTemplateMapping.getQuestionsTemplateId()).orElse(new QuestionsTemplate());
            QuestionsRequestDTO questionsRequestDTO = new QuestionsRequestDTO();
            questionsRequestDTO.setId(elementQuestionsTemplateMapping.getId());
            questionsRequestDTO.setCreatedAt(elementQuestionsTemplateMapping.getCreatedAt());
            questionsRequestDTO.setUpdatedAt(elementQuestionsTemplateMapping.getUpdatedAt());
            questionsRequestDTO.setCreatedBy(elementQuestionsTemplateMapping.getCreatedBy());
            questionsRequestDTO.setUpdatedBy(elementQuestionsTemplateMapping.getUpdatedBy());
            questionsRequestDTO.setTemplateName(questionsTemplate.getTemplateName());
            questionsRequestDTO.setTemplateDescription(questionsTemplate.getTemplateDescription());
            questionsRequestDTO.setQuestionsTemplateType(questionsTemplate.getQuestionsTemplateType().name());
            questionsRequestDTO.setActive(questionsTemplate.getActive());
            questionsRequestDTO.setMandatory(questionsTemplate.getMandatory());
            questionsRequestDTO.setElementId(elementQuestionsTemplateMapping.getElementId());
            questionsRequestDTO.setElementType(elementQuestionsTemplateMapping.getElementType().name());
            questionsRequestDTO.setVersion(elementQuestionsTemplateMapping.getVersion());
            questionsRequestDTO.setParentVersion(elementQuestionsTemplateMapping.getParentVersion());

            // Fetch questions and answers
            List<Questions> questions = questionsRepo.findByParentQuestionId(elementQuestionsTemplateMapping.getId());
            List<QuestionDTO> questionDTOs = new ArrayList<>();
            for (Questions question : questions) {
                QuestionsAnswers questionsAnswers = questionsAnswersRepo.findByQuestionId(question.getId()).orElse(new QuestionsAnswers());
                QuestionDTO questionDTO = getQuestionDTO(question, questionsAnswers);
                questionDTOs.add(questionDTO);
            }
            questionsRequestDTO.setQuestionAnswers(questionDTOs);
            questionsRequestDTOs.add(questionsRequestDTO);
        }

        return questionsRequestDTOs;
    }

    private static QuestionDTO getQuestionDTO(Questions question, QuestionsAnswers questionsAnswers) {
        QuestionDTO questionDTO = new QuestionDTO();
        questionDTO.setId(question.getId());
        questionDTO.setQuestion(question.getQuestion());
        questionDTO.setFieldType(question.getFieldType().name());
        questionDTO.setRequired(question.getRequired());
        questionDTO.setAnswer(questionsAnswers.getAnswer());
        questionDTO.setNote(questionsAnswers.getNotes());
        questionDTO.setOptionType(question.getOptionType().name());
        return questionDTO;
    }

}
