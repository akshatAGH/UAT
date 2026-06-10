/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.service;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates that AI-generated SQL is a single read-only {@code SELECT} (or {@code WITH ... SELECT}).
 * Blocks all write/DDL/administration statements before execution.
 */
final class AiSqlQueryValidator {

    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LINE_COMMENT = Pattern.compile("--[^\n\r]*");
    private static final Pattern STRING_LITERAL = Pattern.compile("'(?:''|[^'])*'|\"(?:\"\"|[^\"])*\"");
    private static final Pattern FORBIDDEN_KEYWORD = Pattern.compile(
            "(?i)\\b(insert|update|delete|merge|replace|upsert|truncate|alter|create|drop|rename|grant|revoke|"
                    + "call|execute|prepare|deallocate|set|use|lock|unlock|load|import|handler|kill|repair|optimize|"
                    + "analyze|checksum|flush|reset|purge|commit|rollback|savepoint|start|begin|xa|backup|restore|"
                    + "clone|shutdown|install|unload|outfile|dumpfile)\\b"
    );

    private static final Pattern FORBIDDEN_SELECT_MODIFIERS = Pattern.compile(
            "(?i)\\b(for\\s+update|lock\\s+in\\s+share\\s+mode)\\b"
                    + "|into\\s+(outfile|dumpfile|@|[a-zA-Z0-9_`]+)"
    );

    private AiSqlQueryValidator() {
    }

    static String sanitize(String query) {
        return stripTrailingSemicolons(query == null ? "" : query.trim());
    }

    static Optional<String> validate(String query) {
        String trimmed = sanitize(query);
        if (trimmed.isBlank()) {
            return Optional.of("Error: Query is empty. Only read-only SELECT queries are allowed.");
        }

        String normalized = normalize(trimmed);
        if (containsStatementSeparator(stripStringLiterals(normalized))) {
            return Optional.of("Error: Multiple SQL statements are not allowed. Send one SELECT only (no semicolon).");
        }
        String firstKeyword = firstKeyword(normalized);
        if (!"select".equals(firstKeyword) && !"with".equals(firstKeyword)) {
            return Optional.of("Error: Only read-only SELECT queries are allowed. Writes and DDL are blocked.");
        }

        String scanTarget = stripStringLiterals(normalized);
        if (FORBIDDEN_KEYWORD.matcher(scanTarget).find()) {
            return Optional.of("Error: Query contains forbidden SQL (writes/DDL/admin commands are not allowed).");
        }
        if (FORBIDDEN_SELECT_MODIFIERS.matcher(scanTarget).find()) {
            return Optional.of("Error: Query contains forbidden SELECT modifiers (e.g. INTO OUTFILE, FOR UPDATE).");
        }

        return Optional.empty();
    }

    private static String normalize(String sql) {
        String withoutBlock = BLOCK_COMMENT.matcher(sql).replaceAll(" ");
        String withoutLine = LINE_COMMENT.matcher(withoutBlock).replaceAll(" ");
        return withoutLine.replaceAll("\\s+", " ").trim();
    }

    private static String stripStringLiterals(String sql) {
        return STRING_LITERAL.matcher(sql).replaceAll("''");
    }

    private static String stripTrailingSemicolons(String sql) {
        return sql.replaceAll(";+\\s*$", "").trim();
    }

    /**
     * True when a semicolon separates two statements (not a trailing terminator).
     */
    private static boolean containsStatementSeparator(String sqlWithoutLiterals) {
        return sqlWithoutLiterals.contains(";");
    }

    private static String firstKeyword(String normalized) {
        int space = normalized.indexOf(' ');
        String token = space < 0 ? normalized : normalized.substring(0, space);
        return token.toLowerCase();
    }
}
