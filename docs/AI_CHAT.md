# Mill Mitra AI Chatbot

Natural-language assistant over mill operational data. Ported from the Node chatbot service into Spring Boot; uses the *
*same MySQL datasource** as the main application (via `JdbcTemplate` / `spring.datasource.*`).

## Configuration

### Feature flag (module on/off)

The AI module beans (`AiProperties`, OpenAI client, services, controller) are registered only when:

| Key                       | Base default                    | Description                                  |
|---------------------------|---------------------------------|----------------------------------------------|
| `feature.ai.chat.enabled` | `false` in `feature.properties` | Enable AI chat for the active Spring profile |

Override per profile in `feature_{profile}.properties` (e.g. `feature_local.properties` sets `true` for local dev).

### Application properties (when feature is enabled)

Configure in `application.properties` or `application-{profile}.properties`:

| Property                             | Example       | Description                              |
|--------------------------------------|---------------|------------------------------------------|
| `millmitra.ai.openai-api-key`        | `sk-...`      | OpenAI API key                           |
| `millmitra.ai.model`                 | `gpt-4o-mini` | Chat model                               |
| `millmitra.ai.max-completion-tokens` | `4096`        | Max tokens per completion                |
| `millmitra.ai.max-tool-rounds`       | `8`           | Max SQL tool-call loops per user message |

Example (`application.properties`):

```properties
millmitra.ai.openai-api-key=sk-...
millmitra.ai.model=gpt-4o-mini
millmitra.ai.max-completion-tokens=4096
millmitra.ai.max-tool-rounds=8
```

Use profile-specific files for environment-specific values; do not commit production secrets.

## API

Base path: `/api/v1/mill-mitra/ai`

Requires JWT authentication and `Process_language` header (same as other v1 APIs).

### POST `/chat`

**Body:**

```json
{
  "query": "How many active customers do we have?",
  "sessionId": "optional-session-id"
}
```

**Response** (`GlobalResponse`):

```json
{
  "status": 200,
  "data": {
    "query": "How many active customers do we have?",
    "response": "...",
    "sessionId": "optional-session-id"
  },
  "message": "AI response generated successfully."
}
```

`sessionId` keeps conversation context in memory (per server instance). Omit to use `default-session`.

### DELETE `/chat/session?sessionId=...`

Clears in-memory history for a session.

### GET `/health`

Returns AI module availability (does not call OpenAI).

## Security

- Only **SELECT** (or **WITH … SELECT**) queries are executed.
- Blocked before execution: `INSERT`, `UPDATE`, `DELETE`, `TRUNCATE`, `ALTER`, `CREATE`, `DROP`, `REPLACE`, `MERGE`,
  grants, locks, `SELECT … INTO OUTFILE`, `FOR UPDATE`, multiple statements (`;`), and other write/DDL/admin keywords.
- Queries run inside a **read-only transaction** (`@Transactional(readOnly = true)`).
- Non-ADMIN users receive mill-scoping instructions based on JWT `AuthUserDetails.mills`.
- Active rows are filtered with `deleted = 'false'` (TEXT column stores JSON boolean strings, not 0/1).

## Package layout

```
com.upheadmanagment.millmitra.ai
├── config       AiProperties, AiAutoConfiguration (OpenAI client), AiFeatureKeys
├── service      AiSchemaService, AiSqlQueryService, AiChatService
controllers.ai   AiChatController
```
