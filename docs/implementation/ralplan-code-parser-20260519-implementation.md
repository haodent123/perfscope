# Implementation Plan: Structured Java Code Parsing for LLM Analysis Context

**Based on:** ralplan-code-parser-20260519-v2.md  
**Status:** Ready for execution  
**Target:** perf-server + perf-dashboard  
**JDK:** 21 (project compiles at source 17, JDK 21 runtime)  
**Spring Boot:** 3.2.5  
**MyBatis-Plus:** 3.5.12  
**Jackson:** 2.15.4  
**JUnit:** 5.10.2  
**Mockito:** 5.11.0  

---

## Reference Material

- **Design Plan:** `.omc/plans/ralplan-code-parser-20260519-v2.md`
- **Reference Parser (TS):** `F:\workspace\analyze-project-ai\src\core\utils\java-parser.ts`
- **Reference Types (TS):** `F:\workspace\analyze-project-ai\src\core\types\index.ts`
- **Review v1:** `docs/code-review/ralplan-code-parser-20260519-v1-review.md`
- **Review v2:** `docs/code-review/ralplan-code-parser-20260519-v2-review.md`

---

## Existing Files to Modify

| File | Purpose |
|------|---------|
| `perf-server/src/main/java/com/perfscope/server/entity/AnalysisTask.java` | Add `parsedMetadata` field |
| `perf-server/src/main/java/com/perfscope/server/llm/PromptBuilder.java` | Add `buildEnrichedUserPrompt()` method |
| `perf-server/src/main/java/com/perfscope/server/analysis/AnalysisTaskService.java` | Integrate parser, store metadata, fallback logic |
| `perf-dashboard/src/views/AnalysisView.vue` | Add Code Structure collapsible section |

---

## New Files to Create

### Backend (perf-server)

| File | Description |
|------|-------------|
| `perf-server/src/main/java/com/perfscope/server/parser/CodeStructure.java` | Root DTO: class info, methods, fields, SQL, checks |
| `perf-server/src/main/java/com/perfscope/server/parser/MethodInfo.java` | Method DTO |
| `perf-server/src/main/java/com/perfscope/server/parser/ParamInfo.java` | Parameter DTO |
| `perf-server/src/main/java/com/perfscope/server/parser/FieldInfo.java` | Field DTO |
| `perf-server/src/main/java/com/perfscope/server/parser/AnnotationInfo.java` | Annotation DTO |
| `perf-server/src/main/java/com/perfscope/server/parser/SqlInfo.java` | SQL DTO |
| `perf-server/src/main/java/com/perfscope/server/parser/JavaSourceParser.java` | Core parser orchestrator |
| `perf-server/src/main/java/com/perfscope/server/parser/SourcePreprocessor.java` | Comment/string masking state machine |
| `perf-server/src/main/java/com/perfscope/server/parser/ParserConfig.java` | Thresholds |
| `perf-server/src/main/java/com/perfscope/server/parser/StaticChecks.java` | Lightweight static analysis |
| `perf-server/src/main/resources/db/migration/V5__parsed_metadata.sql` | Flyway migration |

### Backend Tests

| File | Description |
|------|-------------|
| `perf-server/src/test/java/com/perfscope/server/parser/SourcePreprocessorTest.java` | State machine tests |
| `perf-server/src/test/java/com/perfscope/server/parser/JavaSourceParserTest.java` | Parser tests |
| `perf-server/src/test/java/com/perfscope/server/parser/StaticChecksTest.java` | Static check tests |
| `perf-server/src/test/java/com/perfscope/server/llm/PromptBuilderTest.java` | Enriched prompt format tests |

---

## Implementation Steps

### Step 1: Create Java Source Parser (Size: L, 2-3 days)

**Goal:** Port the proven regex-based parser from `analyze-project-ai` to Java.

**Key Requirements:**
- `SourcePreprocessor` must implement a character-level state machine with states: NORMAL, LINE_COMMENT, BLOCK_COMMENT, STRING, CHAR, **TEXT_BLOCK** (enhancement over TS ref)
- Preprocessor output: same-length string with comments/strings replaced by spaces, newlines preserved
- `JavaSourceParser.parse(String sourceCode)` returns `CodeStructure` or `null` if unparseable
- `inferLayer()` covers all 13 classifications from v2 spec
- `calculateComplexity()` uses simplified McCabe algorithm exactly as documented
- `extractSqlStrings()` supports: string literals, `@Select/@Insert/@Update/@Delete/@Query` annotations, StringBuilder `.append()` chains, string `+` concatenation (port from TS ref)
- `extractTablesFromSQL()` uses FROM/JOIN/INSERT INTO/UPDATE/DELETE FROM heuristic
- Degraded mode triggered at > 200KB source
- Fail-open: any exception returns `null`, caller falls back to raw prompt

**Validation Gate:**
- Unit tests pass for SourcePreprocessor (all cases from v2 spec + text block)
- Unit tests pass for JavaSourceParser (Spring controller, service with SQL, generics, inner class, lambda, enum, multi-line annotation, text block, >200KB degraded mode)
- Parser runs against `perf-test-app` and `perf-server` own sources without NPE/crash

---

### Step 2: Add parsed_metadata Column (Size: S, <1 hour)

**Goal:** Database schema + entity update.

**Key Requirements:**
- Flyway migration `V5__parsed_metadata.sql` (verified V1-V4 exist, V5 available)
- MySQL JSON column type: `ALTER TABLE analysis_task ADD COLUMN parsed_metadata JSON NULL`
- Add `private String parsedMetadata;` to `AnalysisTask.java` with getter/setter

**Validation Gate:**
- Migration file placed in correct Flyway directory
- Entity compiles

---

### Step 3: Enhance PromptBuilder (Size: M, 4-6 hours)

**Goal:** Generate structured code summary before raw source in prompt.

**Key Requirements:**
- Add `buildEnrichedUserPrompt(AnalysisTask task, CodeStructure structure)` method
- Normal mode output format matches v2 spec exactly
- Degraded mode output format matches v2 spec exactly
- Keep existing `buildUserPrompt()` unchanged for fallback
- Update `buildSystemPrompt()` to instruct LLM to use structure overview for prioritization
- Static check findings rendered inline (method-level warnings)

**Validation Gate:**
- Unit test verifies output contains expected sections for normal mode
- Unit test verifies output contains expected sections for degraded mode
- Unit test verifies fallback method is unchanged

---

### Step 4: Integrate Parser into AnalysisTaskService (Size: M, 2-4 hours)

**Goal:** Wire parser into task execution flow.

**Key Requirements:**
- Inject `JavaSourceParser` into `AnalysisTaskService`
- In `executeTask()`:
  1. If `task.getSourceCode()` is not null/blank, try parse
  2. On success: serialize `CodeStructure` to JSON via `ObjectMapper`, store in `task.setParsedMetadata(json)`, call `buildEnrichedUserPrompt()`
  3. On any exception: log warning, set `parsedMetadata=null`, call `buildUserPrompt()` fallback
  4. Persist `parsed_metadata` via `analysisTaskMapper.updateById(task)` after execution
- Do NOT block cache logic — parser runs only during actual LLM analysis, not cache hit path

**Validation Gate:**
- Integration test: parse success stores JSON in DB
- Integration test: parse failure falls back to raw prompt, task status still SUCCESS/FAILED based on LLM response

---

### Step 5: Frontend — AnalysisView.vue (Size: S, 3-4 hours)

**Goal:** Display parsed structure with color-coded complexity.

**Key Requirements:**
- Add collapsible "Code Structure" section below status badge, above bottleneck (or adjacent to analysis result)
- Parse `parsedMetadata` JSON from API response (`task.parsedMetadata`)
- Display: class info, method list with complexity color-coding (green < 10, yellow 10-20, red > 20), field list, SQL summary, static check warnings
- Parser status indicator: green dot + "Structured analysis" when `parsedMetadata != null`, gray dot + "Raw analysis" when null
- Section hidden when `parsedMetadata` is null
- Use existing CSS variables and style patterns (no external UI lib)

**Validation Gate:**
- Component renders without errors when `parsedMetadata` present
- Component renders without errors when `parsedMetadata` absent
- Color coding matches thresholds

---

### Step 6: Testing & Validation Gate (Size: L, 1 day)

**Goal:** Full test coverage + validation against real code.

**Test Matrix:**

| Test | Target | Expected |
|------|--------|----------|
| Preprocessor: comment with `}` | `SourcePreprocessor` | Brace count unaffected |
| Preprocessor: string with `{` | `SourcePreprocessor` | Brace count unaffected |
| Preprocessor: text block | `SourcePreprocessor` | Content masked, newlines preserved |
| Parser: Spring controller | `JavaSourceParser` | Methods, annotations, fields extracted |
| Parser: service with SQL | `JavaSourceParser` | SQL string literals detected, table names extracted |
| Parser: generics | `JavaSourceParser` | `<T extends Comparable<T>>` parsed correctly |
| Parser: inner class | `JavaSourceParser` | Inner class methods extracted (ownership best-effort) |
| Parser: lambda | `JavaSourceParser` | Lambda not treated as method body |
| Parser: enum | `JavaSourceParser` | Enum with constructor/methods parsed |
| Parser: multi-line annotation | `JavaSourceParser` | `@Cacheable(key="...", unless="...")` parsed |
| Parser: >200KB file | `JavaSourceParser` | `degraded=true`, class-level only |
| StaticChecks: method >100 lines | `StaticChecks` | HIGH flag |
| StaticChecks: complexity >20 | `StaticChecks` | HIGH flag |
| PromptBuilder: enriched format | `PromptBuilder` | Contains "## Code Structure Overview" section |
| PromptBuilder: degraded format | `PromptBuilder` | Contains "(large file — class-level only)" |
| Service: parse success | `AnalysisTaskService` | `parsed_metadata` column populated |
| Service: parse failure | `AnalysisTaskService` | Falls back, no exception thrown |
| Validation: perf-test-app | `JavaSourceParser` | Runs without crash |
| Validation: perf-server sources | `JavaSourceParser` | Runs without crash |

---

## Known Constraints

1. **No Lombok** — All DTOs need explicit getters/setters (or use records where appropriate; but Jackson serialization of records works fine in 2.15.4)
2. **No external UI library** — Frontend uses pure Vue 3 + custom CSS
3. **MySQL JSON column** — Store as JSON string; Jackson `ObjectMapper` for serialization/deserialization
4. **Flyway enabled** — Migration must be placed in `src/main/resources/db/migration/`
5. **MyBatis-Plus** — Entity field `parsedMetadata` maps to column `parsed_metadata` automatically via camelCase→snake_case convention

---

## Subagent Execution Order

```
Step 1 (coder) ──► Step 2 (coder) ──► Step 3 (coder) ──► Step 4 (coder) ──► Step 5 (coder) ──► Step 6 (coder)
       ▲                ▲                ▲                ▲                ▲                ▲
       │                │                │                │                │                │
    Reviewer       Reviewer         Reviewer         Reviewer         Reviewer         Reviewer
    (verify)       (verify)         (verify)         (verify)         (verify)         (verify)
```

Each step:
1. Dispatch `coder` subagent with full context + this plan + design doc + reference code
2. Wait for completion
3. Run verification (compile, test, review changes)
4. If pass → proceed to next step
5. If fail → fix or redispatch

---

## Success Criteria

- [ ] All new files compile without errors
- [ ] All unit tests pass (`mvn test -pl perf-server`)
- [ ] `parsed_metadata` column exists and is populated on parse success
- [ ] Parser failure does not break analysis flow
- [ ] Frontend displays code structure when available
- [ ] Validation gate: parser runs against perf-test-app and perf-server sources without crash
