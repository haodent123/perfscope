# Tax Data Sync Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Add a new real-time tax data endpoint that fetches 9 tax query combinations, decrypts each response, returns the aggregated JSON to the caller, and saves one parsed JSON snapshot file locally without writing to the database.

**Architecture:** Keep this separate from `getTbDataSync`. Add one new controller/service endpoint for synchronous tax retrieval, build the 9-query matrix in a small support class with unit tests, implement the low-level tax HTTP request in `common.java`, and aggregate the decrypted payloads as raw JSON objects so the downstream system receives the original structure with minimal reshaping.

**Tech Stack:** Spring Boot, Jeecg `Result`, Java 8 time/date APIs, FastJSON `JSONObject`, existing `common.java` HTTP/decrypt helpers, JUnit via Maven Surefire.

---

### Task 1: Add Tax Query Support Models And Pure Helper Tests

**Files:**
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxDataRequest.java`
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxDateRange.java`
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxQueryTask.java`
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxQueryItemResult.java`
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupport.java`
- Create: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java`
- Reference: `docs/superpowers/specs/2026-04-09-tax-data-sync-design.md`

**Step 1: Write the failing tests for date window generation**

Add a test for the default window:

```java
@Test
public void buildDefaultRange_shouldMatchBusinessSampleWindow() {
    LocalDate today = LocalDate.of(2026, 4, 9);

    TaxDateRange range = TaxDataSupport.buildDateRange(null, null, today);

    assertEquals("2026-03-26", range.getStartDate());
    assertEquals("2026-04-10", range.getEndDate());
}
```

Keep one implementation rule after clarifying the exact offset in code comments. Use the sample-consistent window rule: `startDate = today - 14 days`, `endDate = today + 1 day`.

**Step 2: Run the tests to verify they fail**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- FAIL because `TaxDataSupport` and related model classes do not exist yet

**Step 3: Write the minimal support classes**

Implement:

- `TaxDataRequest`
  - `company`
  - `startDate`
  - `endDate`
  - `saveFile`
- `TaxDateRange`
  - `startDate`
  - `endDate`
- `TaxQueryTask`
  - `extendField3`
  - `taxCategoryName`
  - `statusType`
  - `statusName`
  - `sourceUrl`
  - `dateStartField`
  - `dateEndField`
- `TaxQueryItemResult`
  - `extendField3`
  - `taxCategoryName`
  - `statusType`
  - `statusName`
  - `sourceUrl`
  - `dateFieldStart`
  - `dateFieldEnd`
  - `JSONObject data`
  - `String error`
- `TaxDataSupport`
  - `buildDateRange(...)`
  - `buildQueryTasks(TaxDataRequest request, TaxDateRange range)`

`buildQueryTasks(...)` must return exactly 9 tasks:

- `extendField3 = 1, 7, 9`
- for each one:
  - unpaid: `queryCusEpiTaxRecodes`, `genDateStart/genDateEnd`
  - processing: `querySwEpiTaxPreocessRecodes`, `updateTimeStart/updateTimeEnd`
  - paid: `querySwHisEpiTaxSuccessRecodes`, `dealTimeStart/dealTimeEnd`

Do **not** create a giant `TaxBillRecord` class for all row fields. The downstream requirement is raw-structure passthrough, so `rows` should remain `JSONObject` / `JSONArray` based.

**Step 4: Add failing tests for the 9-task matrix**

Add tests like:

```java
@Test
public void buildQueryTasks_shouldProduceNineRequests() {
    TaxDataRequest request = new TaxDataRequest();
    request.setCompany("3206980081");

    TaxDateRange range = new TaxDateRange("2026-03-26", "2026-04-10");
    List<TaxQueryTask> tasks = TaxDataSupport.buildQueryTasks(request, range);

    assertEquals(9, tasks.size());
}
```

```java
@Test
public void buildQueryTasks_shouldMapDateFieldsPerStatus() {
    TaxDataRequest request = new TaxDataRequest();
    request.setCompany("3206980081");

    TaxDateRange range = new TaxDateRange("2026-03-26", "2026-04-10");
    List<TaxQueryTask> tasks = TaxDataSupport.buildQueryTasks(request, range);

    assertTrue(tasks.stream().anyMatch(t ->
        "1".equals(t.getExtendField3())
            && "unpaid".equals(t.getStatusType())
            && "genDateStart".equals(t.getDateStartField())
            && "genDateEnd".equals(t.getDateEndField())
    ));

    assertTrue(tasks.stream().anyMatch(t ->
        "7".equals(t.getExtendField3())
            && "processing".equals(t.getStatusType())
            && "updateTimeStart".equals(t.getDateStartField())
            && "updateTimeEnd".equals(t.getDateEndField())
    ));

    assertTrue(tasks.stream().anyMatch(t ->
        "9".equals(t.getExtendField3())
            && "paid".equals(t.getStatusType())
            && "dealTimeStart".equals(t.getDateStartField())
            && "dealTimeEnd".equals(t.getDateEndField())
    ));
}
```

**Step 5: Run the tests and make them pass**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- PASS

**Step 6: Commit**

```bash
git add Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxDataRequest.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxDateRange.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxQueryTask.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/model/tax/TaxQueryItemResult.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupport.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java
git commit -m "feat: add tax query support models"
```

### Task 2: Add Low-Level Tax HTTP Fetch And Decrypt Support

**Files:**
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/utils/common.java`
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java`
- Reference: `docs/text/同步税单数据对应请求的接口.txt`
- Reference: `docs/text/decrypted-1.json`

**Step 1: Write a failing test for request parameter assembly**

Add a test for generating the `fromCondition` body map:

```java
@Test
public void buildTaxRequestParams_shouldSetExtendField3AndDateFields() {
    TaxQueryTask task = new TaxQueryTask();
    task.setExtendField3("1");
    task.setStatusType("unpaid");
    task.setDateStartField("genDateStart");
    task.setDateEndField("genDateEnd");

    JSONObject params = TaxDataSupport.buildTaxFromCondition(task, "2026-03-26", "2026-04-10");

    assertEquals("1", params.getString("extendField3"));
    assertEquals("2026-03-26", params.getString("genDateStart"));
    assertEquals("2026-04-10", params.getString("genDateEnd"));
}
```

Add another one for processing / paid date field names.

**Step 2: Run the test to verify it fails**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- FAIL because `buildTaxFromCondition(...)` does not exist

**Step 3: Implement minimal request-assembly support**

In `TaxDataSupport`, add:

- `buildTaxFromCondition(TaxQueryTask task, String startDate, String endDate)`
- `buildTaxRequestUrl(TaxQueryTask task, JSONObject fromCondition, long timestamp)`

Constraints:

- Preserve the original single-window field names exactly
- Only vary:
  - `extendField3`
  - the two date field names for that status
  - `_` timestamp

Do not over-abstract every fixed blank field. Keep the payload explicit so future maintainers can compare it to the attachment file line by line.

**Step 4: Add a new low-level method in `common.java`**

Add one tax-specific method, for example:

```java
public static String taxQuery(Map data) throws Exception
```

Responsibilities:

- read cookie by `company` / `cookie_type`
- build the target URL using task metadata
- execute the HTTP request
- return the encrypted response string

Do not mix aggregation logic into `common.java`. Keep it low-level like existing `customQueryList` / `hezhuQueryList`.

**Step 5: Add decrypt support usage**

In the service layer later we will decode the returned string. If tax uses an existing `nodeParse(...)` entrypoint, keep decryption invocation outside `common.java` so fetch and decode remain separable.

If tax requires a dedicated `nodeParse` algorithm name or key type, add only the smallest new branch necessary and document the cookie/key type with comments.

**Step 6: Run the tests**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- PASS for request-assembly tests

**Step 7: Commit**

```bash
git add Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/utils/common.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupport.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java
git commit -m "feat: add tax request fetch support"
```

### Task 3: Add Service Aggregation And Snapshot File Saving

**Files:**
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/IRpaService.java`
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/impl/RpaServiceImpl.java`
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java`
- Create: `F:/workspace/rpa_control/docs/tax-sync/.gitkeep`

**Step 1: Write a failing aggregation test**

Add a pure test for snapshot file naming and aggregation shape in `TaxDataSupportTest`:

```java
@Test
public void buildSnapshotFileName_shouldContainCompanyAndTimestamp() {
    String fileName = TaxDataSupport.buildSnapshotFileName("3206980081", LocalDateTime.of(2026, 4, 9, 14, 30, 0));

    assertTrue(fileName.startsWith("tax-sync-3206980081-20260409-143000"));
    assertTrue(fileName.endsWith(".json"));
}
```

```java
@Test
public void buildResponseEnvelope_shouldPreserveItemMetadata() {
    List<TaxQueryItemResult> items = new ArrayList<>();
    TaxQueryItemResult item = new TaxQueryItemResult();
    item.setExtendField3("1");
    item.setStatusType("paid");
    item.setTaxCategoryName("普通货物税单");
    item.setData(JSONObject.parseObject("{\"errCode\":\"100\"}"));
    items.add(item);

    JSONObject response = TaxDataSupport.buildResponseEnvelope("3206980081", "2026-03-26", "2026-04-10", items, true, "docs/tax-sync/a.json");

    assertEquals("3206980081", response.getString("company"));
    assertEquals(1, response.getJSONArray("items").size());
}
```

**Step 2: Run the tests to verify they fail**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- FAIL because the new aggregation helpers do not exist

**Step 3: Implement service method signature**

In `IRpaService`, add a method like:

```java
Object getTaxData(TaxDataRequest request) throws Exception;
```

In `RpaServiceImpl`, implement it with this order:

1. validate `company`
2. compute date range
3. build 9 query tasks
4. loop through tasks synchronously
5. call `common.taxQuery(...)`
6. decrypt response
7. parse decrypted string into `JSONObject`
8. add one `TaxQueryItemResult` per task
9. build one aggregate `JSONObject`
10. save the aggregate JSON to `docs/tax-sync/` if enabled
11. return the aggregate object

Important:

- no DB insert
- no async execution
- one task failure should not abort the remaining tasks

**Step 4: Save a snapshot file**

Use a deterministic helper in `TaxDataSupport` to create the path:

- directory: `F:/workspace/rpa_control/docs/tax-sync/`
- file name: `tax-sync-<company>-<yyyyMMdd-HHmmss>.json`

File save errors must be caught and recorded in the response:

- `fileSaved`
- `filePath`
- `errors`

**Step 5: Run the tests**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- PASS

**Step 6: Compile the module**

Run:

```bash
mvn -pl jeecg-module-demo -DskipTests compile
```

Expected:

- BUILD SUCCESS

**Step 7: Commit**

```bash
git add Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/IRpaService.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/impl/RpaServiceImpl.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupport.java Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/test/java/org/jeecg/modules/demo/rpa/service/tax/TaxDataSupportTest.java docs/tax-sync/.gitkeep
git commit -m "feat: add tax data aggregation service"
```

### Task 4: Wire The Controller Endpoint And Verify End-To-End Shape

**Files:**
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/controller/RpaController.java`
- Modify: `Rpa_Server/jeecg-boot-master/jeecg-boot-base-core/src/main/java/org/jeecg/config/shiro/ShiroConfig.java`
- Reference: `docs/text/decrypted-1.json`

**Step 1: Write a failing integration-facing test or manual verification note**

If adding a controller test is too expensive in this module right now, add a plan comment and use compile + manual endpoint verification instead. There is currently no `jeecg-module-demo/src/test/java` baseline, so keep this step pragmatic.

Manual verification target:

- endpoint returns `Result`
- `result.company`
- `result.dateRange`
- `result.items`
- each item preserves decrypted JSON structure under `data`

**Step 2: Add the controller method**

Add in `RpaController`:

```java
@AutoLog(value = "getTaxData")
@ApiOperation(value="getTaxData", notes="getTaxData")
@PostMapping(value = "/getTaxData")
public Result getTaxData(@RequestBody TaxDataRequest request) throws Exception {
    Object d = rpaService.getTaxData(request);
    Result result = new Result<>();
    result.setResult(d);
    result.setSuccess(true);
    return result;
}
```

**Step 3: Add Shiro anonymous access if required**

If this endpoint must be callable by the external system without session auth, mirror the existing `/rpa/getTbDataSync` style:

- add `/rpa/getTaxData` -> `anon`

If auth is required, skip this change and document it explicitly.

**Step 4: Compile and verify**

Run:

```bash
mvn -pl jeecg-module-demo -DskipTests compile
```

Expected:

- BUILD SUCCESS

Then perform a manual request against the local endpoint with a valid `company` and verify:

- 9 result items are returned
- date range matches rule
- each item includes `extendField3`, status metadata, and decrypted `data`
- snapshot file is created under `docs/tax-sync/`

**Step 5: Commit**

```bash
git add Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/controller/RpaController.java Rpa_Server/jeecg-boot-master/jeecg-boot-base-core/src/main/java/org/jeecg/config/shiro/ShiroConfig.java
git commit -m "feat: expose tax data sync endpoint"
```

### Task 5: Final Verification And Documentation Touch-Up

**Files:**
- Modify: `docs/getTbDataSync-业务与代码逻辑.md`
- Modify: `docs/superpowers/specs/2026-04-09-tax-data-sync-design.md`
- Modify: `docs/plans/2026-04-09-tax-data-sync.md`

**Step 1: Run the focused tests**

Run:

```bash
mvn -pl jeecg-module-demo -Dtest=TaxDataSupportTest test
```

Expected:

- PASS

**Step 2: Run module compile**

Run:

```bash
mvn -pl jeecg-module-demo -DskipTests compile
```

Expected:

- BUILD SUCCESS

**Step 3: Verify behavior manually**

Checklist:

- endpoint is reachable
- 9 task combinations execute
- date fields differ correctly by status API
- `extendField3` cycles through `1`, `7`, `9`
- decrypted payload is returned, not encrypted payload
- no DB writes were introduced
- snapshot file exists when `saveFile=true`

**Step 4: Update docs if implementation deviated from spec**

The implementation uses the sample-consistent default window rule: `today-14` to `today+1`. Keep this plan and the spec aligned with code.

**Step 5: Final commit**

```bash
git add docs/getTbDataSync-业务与代码逻辑.md docs/superpowers/specs/2026-04-09-tax-data-sync-design.md docs/plans/2026-04-09-tax-data-sync.md
git commit -m "docs: finalize tax data sync documentation"
```
