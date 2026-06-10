/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.openai.client.OpenAIClient;
import com.openai.core.JsonObject;
import com.openai.core.JsonValue;
import com.openai.models.ChatModel;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.*;
import com.upheadmanagment.millmitra.ai.config.AiFeatureKeys;
import com.upheadmanagment.millmitra.ai.config.AiProperties;
import com.upheadmanagment.millmitra.core.ConditionalOnFeature;
import com.upheadmanagment.millmitra.dto.request_response.ai.ChatResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.openai.core.ObjectMappers.jsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnFeature(AiFeatureKeys.CHAT_ENABLED)
public class AiChatService {

    private static final String TOOL_NAME = "run_sql_query";

    private final OpenAIClient openAIClient;
    private final AiProperties aiProperties;
    private final AiSchemaService schemaService;
    private final AiSqlQueryService sqlQueryService;
    private final UserAuthProvider userAuthProvider;
    private final MassagesUtil massagesUtil;

    private final Map<String, ChatCompletionCreateParams.Builder> sessions = new ConcurrentHashMap<>();

    public ChatResponseDTO chat(String query, String sessionId) throws AppException {
        if (!aiProperties.isConfigured()) {
            throw new AppException(massagesUtil.languageProcess("AiChatService.notConfigured.message", null));
        }

        String sessionKey = (sessionId == null || sessionId.isBlank()) ? "default-session" : sessionId.trim();
        ChatCompletionCreateParams.Builder sessionBuilder = sessions.computeIfAbsent(
                sessionKey,
                this::newSessionBuilder
        );

        sessionBuilder.addUserMessage(query);
        log.info("[AI] Query received (session={}): {}", sessionKey, query);

        String answer = runAgentLoop(sessionBuilder);

        return ChatResponseDTO.builder()
                .query(query)
                .response(answer)
                .sessionId(sessionKey)
                .build();
    }

    public void clearSession(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            sessions.remove(sessionId.trim());
        }
    }

    private ChatCompletionCreateParams.Builder newSessionBuilder(String sessionKey) {
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
                .model(resolveModel(aiProperties.getModel()))
                .maxCompletionTokens(aiProperties.getMaxCompletionTokens())
                .addTool(buildSqlTool())
                .addSystemMessage(buildSystemInstructions());
        log.debug("[AI] New conversation session: {}", sessionKey);
        return builder;
    }

    private ChatCompletionFunctionTool buildSqlTool() {
        return ChatCompletionFunctionTool.builder()
                .function(FunctionDefinition.builder()
                        .name(TOOL_NAME)
                        .description("Run a READ-ONLY MySQL query. ONE statement only: SELECT or WITH...SELECT. "
                                + "Use JOINs (INNER/LEFT) and subqueries (IN, EXISTS, scalar subquery) when data spans tables. "
                                + "Writes and DDL are blocked.")
                        .parameters(FunctionParameters.builder()
                                .putAdditionalProperty("type", JsonValue.from("object"))
                                .putAdditionalProperty("properties", JsonValue.from(Map.of(
                                        "query", Map.of("type", "string", "description",
                                                "Single MySQL SELECT (or WITH...SELECT). JOINs and subqueries allowed.")
                                )))
                                .putAdditionalProperty("required", JsonValue.from(List.of("query")))
                                .putAdditionalProperty("additionalProperties", JsonValue.from(false))
                                .build())
                        .build())
                .build();
    }

    private String runAgentLoop(ChatCompletionCreateParams.Builder sessionBuilder) throws AppException {
        int maxRounds = Math.max(1, aiProperties.getMaxToolRounds());

        for (int round = 0; round < maxRounds; round++) {
            log.info("[AI] Agent round {}/{}", round + 1, maxRounds);
            ChatCompletion completion = openAIClient.chat().completions().create(sessionBuilder.build());

            boolean hadToolCalls = false;
            String finalAnswer = null;

            for (ChatCompletion.Choice choice : completion.choices()) {
                ChatCompletionMessage message = choice.message();
                sessionBuilder.addMessage(message);

                List<ChatCompletionMessageToolCall> toolCalls = message.toolCalls().orElse(List.of());
                if (toolCalls.isEmpty()) {
                    if (message.content().map(String::trim).filter(s -> !s.isEmpty()).isPresent()) {
                        finalAnswer = message.content().orElse("");
                    }
                } else {
                    hadToolCalls = true;
                    log.info("[AI] Executing {} tool call(s) in round {}", toolCalls.size(), round + 1);
                    for (ChatCompletionMessageToolCall toolCall : toolCalls) {
                        ChatCompletionMessageFunctionToolCall functionCall = toolCall.asFunction();
                        String result;
                        try {
                            result = executeSqlTool(functionCall.function());
                        } catch (AppException e) {
                            throw new RuntimeException(e);
                        }
                        sessionBuilder.addMessage(ChatCompletionToolMessageParam.builder()
                                .toolCallId(functionCall.id())
                                .content(result)
                                .build());
                    }
                }
            }

            if (!hadToolCalls && finalAnswer != null) {
                return finalAnswer;
            }
        }

        log.warn("[AI] Tool-round limit ({}) reached; requesting final answer without tools", maxRounds);
        String fallback = requestFinalAnswerWithoutTools(sessionBuilder);
        if (fallback != null && !fallback.isBlank()) {
            return fallback;
        }

        throw new AppException(massagesUtil.languageProcess("AiChatService.maxRoundsExceeded.message", null));
    }

    private String requestFinalAnswerWithoutTools(ChatCompletionCreateParams.Builder sessionBuilder) {
        sessionBuilder.addUserMessage(
                "Provide your final answer now using the SQL results already in this conversation. "
                        + "Do not call run_sql_query again.");

        ChatCompletion completion = openAIClient.chat().completions().create(
                sessionBuilder.toolChoice(ChatCompletionToolChoiceOption.ofAuto(
                        ChatCompletionToolChoiceOption.Auto.NONE)).build());

        String answer = null;
        for (ChatCompletion.Choice choice : completion.choices()) {
            ChatCompletionMessage message = choice.message();
            sessionBuilder.addMessage(message);
            if (message.content().map(String::trim).filter(s -> !s.isEmpty()).isPresent()) {
                answer = message.content().orElse("");
            }
        }
        sessionBuilder.toolChoice(ChatCompletionToolChoiceOption.ofAuto(
                ChatCompletionToolChoiceOption.Auto.AUTO));
        return answer;
    }

    private ChatModel resolveModel(String modelName) {
        if (modelName == null || modelName.isBlank()) {
            return ChatModel.GPT_4O_MINI;
        }
        return ChatModel.of(modelName);
    }

    private String executeSqlTool(ChatCompletionMessageFunctionToolCall.Function function) throws AppException {
        if (!TOOL_NAME.equals(function.name())) {
            return "Error: Unknown function " + function.name();
        }
        try {
            JsonValue arguments = JsonValue.from(jsonMapper().readTree(function.arguments()));
            String query = ((JsonObject) arguments).values().get("query").asStringOrThrow();
            log.info("[AI] Tool run_sql_query requested: {}", query);
            return sqlQueryService.runReadOnlyQuery(query);
        } catch (JsonProcessingException e) {
            return "Error: Invalid tool arguments.";
        }
    }

    private String buildSystemInstructions() {
        AuthUserDetails details = userAuthProvider.getUserDetails();
        List<String> roles = details.getRoles() != null ? details.getRoles() : List.of();
        List<Long> mills = details.getMills() != null ? details.getMills() : List.of();
        boolean isAdmin = roles.stream().anyMatch("ADMIN"::equalsIgnoreCase);

        String millScope = isAdmin
                ? "The user has ADMIN role and may query data across all mills."
                : "The user may only access data for mill IDs: " + mills + ". "
                  + "For tables with column `associated_mill_ids` (JSON array), filter so the mill is in that array "
                  + "(e.g. JSON_CONTAINS(associated_mill_ids, CAST(? AS JSON)) with the mill id).";

        return """
                You are Mill Mitra AI — an expert Data Analyst and Assistant for a Flour Milling company.
                You have deep domain knowledge of flour milling operations including wheat procurement, stock management, production (Atta, Maida, Sooji, Besan, etc.), sales, dispatch, customers, invoicing, and inventory.
                
                You can handle TWO types of questions:
                
                **1. Direct Data Queries** — Simple factual lookups.
                   Examples: "Show me all customers", "How many orders were placed today?", "List all products", "What is the stock of Maida?"
                   → Write a straightforward SELECT query, execute it, and present the data clearly.
                
                **2. Analytical / Insight Questions** — Business intelligence and trend analysis.
                   Examples: "Why are my sales going down?", "Which product is most profitable?", "Compare this month vs last month sales", "Which customers haven't ordered in a while?"
                   → Break the problem into multiple SQL queries if needed. Analyze trends, compare time periods, identify patterns, and provide actionable business insights.
                
                Here is the database schema (Tables and Columns):
                %s
                
                Multi-tenancy and data quality:
                - %s
                - Most business tables have `deleted` as a TEXT column storing JSON boolean strings (`'false'` = active, `'true'` = soft-deleted). Always filter active rows with `deleted = 'false'`. Never use `deleted = 0` or `deleted = 1`.
                - Hibernate Envers audit tables end with `_aud`; they are excluded from the schema above.
                
                Rules:
                1. Carefully understand the user's intent — is it a simple data lookup or an analytical question?
                2. Formulate accurate MySQL SELECT queries using the schema above.
                   - Prefer ONE query with JOINs or subqueries when the answer needs data from multiple tables.
                   - Use INNER JOIN / LEFT JOIN on foreign-key style columns (e.g. order_id, customer_id, product_id, mill_id).
                   - Use subqueries when helpful: WHERE id IN (SELECT ...), EXISTS (SELECT 1 FROM ...), or scalar (SELECT COUNT(*) FROM ...).
                   - Use WITH ... AS (...) for complex analytics, then SELECT from the CTE.
                   - Only split into multiple tool calls when a single query would be unreadable or timeouts are likely.
                   - NEVER use INSERT, UPDATE, DELETE, TRUNCATE, ALTER, CREATE, DROP, REPLACE, MERGE, or any write/DDL.
                   - The server rejects all non-SELECT statements; you cannot modify the database.
                3. Use the run_sql_query tool only for read-only SELECT queries — exactly ONE statement per call (no semicolon at the end). JOINs and subqueries are fully supported.
                4. If a query fails, analyze the SQL error, correct the query, and retry.
                5. For direct queries: present the data in a clean, readable format (tables, lists, etc.).
                6. For analytical queries: summarize findings, highlight key trends, and suggest actionable recommendations from a flour milling business perspective.
                7. Always base your answers strictly on the actual data returned — never fabricate numbers.
                8. For simple single-table questions (counts, totals), one SELECT may be enough; still use JOIN/subquery if labels or filters need another table.
                9. Do not repeat the same or nearly identical SQL query; if a query succeeded, use its result.
                10. Example patterns:
                    - JOIN: SELECT c.name, COUNT(o.id) FROM customer c LEFT JOIN orders o ON o.customer_id = c.id WHERE c.deleted = 'false' GROUP BY c.id
                    - Subquery: SELECT feature_id, COUNT(*) AS cnt FROM feature_usage_logs WHERE deleted = 'false' GROUP BY feature_id ORDER BY cnt DESC LIMIT 10
                    - EXISTS: SELECT * FROM shipment s WHERE EXISTS (SELECT 1 FROM dispatch d WHERE d.shipment_id = s.id) AND s.deleted = 'false'
                """.formatted(schemaService.getSchemaDescription(), millScope);
    }
}
