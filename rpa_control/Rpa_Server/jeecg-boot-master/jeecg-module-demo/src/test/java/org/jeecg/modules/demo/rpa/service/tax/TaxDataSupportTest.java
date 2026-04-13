package org.jeecg.modules.demo.rpa.service.tax;

import com.alibaba.fastjson.JSONObject;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryItemResult;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;
import org.jeecg.modules.demo.rpa.service.impl.RpaServiceImpl;
import org.jeecg.modules.utils.danyi.FeeCipher;
import org.junit.Test;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TaxDataSupportTest {

    @Test
    public void buildDateRange_shouldMatchBusinessSampleWindowWhenDatesMissing() {
        LocalDate today = LocalDate.of(2026, 4, 9);

        TaxDateRange range = TaxDataSupport.buildDateRange(null, null, today);

        assertEquals("2026-03-26", range.getStartDate());
        assertEquals("2026-04-10", range.getEndDate());
    }

    @Test
    public void buildQueryTasks_shouldProduceSixRequestsWithoutProcessing() {
        TaxDataRequest request = new TaxDataRequest();
        request.setCompany("3206980081");

        TaxDateRange range = new TaxDateRange("2026-03-26", "2026-04-10");
        List<TaxQueryTask> tasks = TaxDataSupport.buildQueryTasks(request, range);

        assertEquals(6, tasks.size());
    }

    @Test
    public void buildQueryTasks_shouldMapDateFieldsPerStatusWithoutProcessingTasks() {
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

        assertTrue(tasks.stream().noneMatch(t -> "processing".equals(t.getStatusType())));

        assertTrue(tasks.stream().anyMatch(t ->
                "9".equals(t.getExtendField3())
                        && "paid".equals(t.getStatusType())
                        && "dealTimeStart".equals(t.getDateStartField())
                        && "dealTimeEnd".equals(t.getDateEndField())
        ));
    }

    @Test
    public void buildTaxFromCondition_shouldSetFieldsForUnpaidStatus() {
        TaxQueryTask task = new TaxQueryTask();
        task.setExtendField3("1");
        task.setStatusType("unpaid");
        task.setDateStartField("genDateStart");
        task.setDateEndField("genDateEnd");

        JSONObject params = TaxDataSupport.buildTaxFromCondition(task, "2026-03-26", "2026-04-10");

        assertEquals("1", params.getString("extendField3"));
        assertEquals("2026-03-26", params.getString("genDateStart"));
        assertEquals("2026-04-10", params.getString("genDateEnd"));
        assertEquals("N", params.getString("transStatus"));
    }

    @Test
    public void buildTaxFromCondition_shouldUseStatusSpecificDateFields() {
        TaxQueryTask paidTask = new TaxQueryTask();
        paidTask.setExtendField3("9");
        paidTask.setStatusType("paid");
        paidTask.setSourceUrl("querySwHisEpiTaxSuccessRecodes");
        paidTask.setDateStartField("dealTimeStart");
        paidTask.setDateEndField("dealTimeEnd");

        JSONObject paidParams = TaxDataSupport.buildTaxFromCondition(paidTask, "2026-03-26", "2026-04-10");
        assertEquals("2026-03-26", paidParams.getString("dealTimeStart"));
        assertEquals("2026-04-10", paidParams.getString("dealTimeEnd"));
        assertEquals("1", paidParams.getString("isNeedCount"));

        String url = TaxDataSupport.buildTaxRequestUrl(paidTask, paidParams, 1775694388083L);
        assertTrue(url.contains("querySwHisEpiTaxSuccessRecodes"));
        assertTrue(url.contains("fromCondition="));
        assertTrue(url.endsWith("_=1775694388083"));
    }

    @Test
    public void buildTaxRequestUrl_shouldSupportExplicitPageSizeAndOffset() {
        TaxQueryTask task = new TaxQueryTask();
        task.setSourceUrl("querySwHisEpiTaxSuccessRecodes");

        JSONObject params = new JSONObject();
        params.put("extendField3", "9");
        params.put("dealTimeStart", "2026-03-26");
        params.put("dealTimeEnd", "2026-04-10");

        String url = TaxDataSupport.buildTaxRequestUrl(task, params, 1775694388083L, 50, 100);

        assertTrue(url.contains("querySwHisEpiTaxSuccessRecodes"));
        assertTrue(url.contains("limit=50"));
        assertTrue(url.contains("offset=100"));
        assertTrue(url.endsWith("_=1775694388083"));
    }

    @Test
    public void buildDetailUrls_shouldPreservePagingAndRequiredIdentifiers() {
        String detailUrl = TaxDataSupport.buildTaxDetailRequestUrl("HEAD-1", 1775781026144L, 50, 0);
        String categoryUrl = TaxDataSupport.buildTaxCategoryRequestUrl("SW-1", 1775781026147L, 50, 50);
        String subUrl = TaxDataSupport.buildTaxSubRequestUrl("SW-1", "1", 1775781026148L, 50, 100);

        assertTrue(detailUrl.contains("queryTaxDetailByExpAndPage"));
        assertTrue(detailUrl.contains("taxHeadSeqNo=HEAD-1"));
        assertTrue(detailUrl.contains("limit=50"));
        assertTrue(detailUrl.contains("offset=0"));
        assertTrue(detailUrl.endsWith("_=1775781026144"));

        assertTrue(categoryUrl.contains("querySwHisEpiTaxcatgRecodes"));
        assertTrue(categoryUrl.contains("swTaxId=SW-1"));
        assertTrue(categoryUrl.contains("offset=50"));
        assertTrue(categoryUrl.endsWith("_=1775781026147"));

        assertTrue(subUrl.contains("querySwHisEpiTaxSubRecodes"));
        assertTrue(subUrl.contains("swTaxId=SW-1"));
        assertTrue(subUrl.contains("txcatgId=1"));
        assertTrue(subUrl.contains("offset=100"));
        assertTrue(subUrl.endsWith("_=1775781026148"));
    }

    @Test
    public void buildSnapshotFileName_shouldContainCompanyAndTimestamp() {
        String fileName = TaxDataSupport.buildSnapshotFileName(
                "3206980081",
                LocalDateTime.of(2026, 4, 9, 14, 30, 0)
        );

        assertTrue(fileName.startsWith("tax-sync-3206980081-20260409-143000"));
        assertTrue(fileName.endsWith(".json"));
    }

    @Test
    public void buildResponseEnvelope_shouldPreserveItemMetadata() {
        List<TaxQueryItemResult> items = new ArrayList<TaxQueryItemResult>();
        TaxQueryItemResult item = new TaxQueryItemResult();
        item.setExtendField3("1");
        item.setStatusType("paid");
        item.setTaxCategoryName("普通货物税单");
        item.setData(JSONObject.parseObject("{\"errCode\":\"100\"}"));
        items.add(item);

        JSONObject response = TaxDataSupport.buildResponseEnvelope(
                "3206980081",
                "2026-03-26",
                "2026-04-10",
                items,
                true,
                "docs/tax-sync/a.json"
        );

        assertEquals("3206980081", response.getString("company"));
        assertEquals(1, response.getJSONArray("items").size());
        assertEquals(true, response.getBoolean("fileSaved"));
    }

    @Test
    public void decryptTaxPayload_shouldUseFeeCipherForQuotedPayload() throws Exception {
        String plain = "{\"errCode\":\"100\",\"rows\":[]}";
        String encrypted = FeeCipher.encryptMenuTypeStr(plain);

        RpaServiceImpl service = new RpaServiceImpl();
        Method method = RpaServiceImpl.class.getDeclaredMethod("decryptTaxPayload", String.class);
        method.setAccessible(true);

        String decrypted = (String) method.invoke(service, JSONObject.toJSONString(encrypted));

        assertEquals(plain, decrypted);
    }
}
