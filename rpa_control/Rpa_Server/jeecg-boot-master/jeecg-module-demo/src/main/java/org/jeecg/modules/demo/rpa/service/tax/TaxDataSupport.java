package org.jeecg.modules.demo.rpa.service.tax;

import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryItemResult;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class TaxDataSupport {
    private TaxDataSupport() {
    }

    public static final int TAX_PAGE_SIZE = 50;

    public static TaxDateRange buildDateRange(String startDate, String endDate, LocalDate today) {
        LocalDate currentDate = today == null ? LocalDate.now() : today;
        String resolvedStartDate = StringUtils.isBlank(startDate)
                ? currentDate.minusDays(14).toString()
                : startDate;
        String resolvedEndDate = StringUtils.isBlank(endDate)
                ? currentDate.plusDays(1).toString()
                : endDate;
        return new TaxDateRange(resolvedStartDate, resolvedEndDate);
    }

    public static List<TaxQueryTask> buildQueryTasks(TaxDataRequest request, TaxDateRange range) {
        List<TaxQueryTask> tasks = new ArrayList<TaxQueryTask>();
        addTasks(tasks, "1", "普通货物税单");
        addTasks(tasks, "7", "低值快速货物税单");
        addTasks(tasks, "9", "单证册滞报金");
        return tasks;
    }

    public static JSONObject buildTaxFromCondition(TaxQueryTask task, String startDate, String endDate) {
        JSONObject fromCondition = new JSONObject();
        if ("unpaid".equals(task.getStatusType())) {
            fromCondition.put("entryId", "");
            fromCondition.put("taxId", "");
            fromCondition.put("billNo", "");
            fromCondition.put("contrNo", "");
            fromCondition.put("ownerName", "");
            fromCondition.put("agentName", "");
            fromCondition.put("taxType", "");
            fromCondition.put("declPort", "");
            fromCondition.put("tradeName", "");
            fromCondition.put("extendField1", "");
            fromCondition.put(task.getDateStartField(), startDate);
            fromCondition.put(task.getDateEndField(), endDate);
            fromCondition.put("extendField3", task.getExtendField3());
            fromCondition.put("transStatus", "N");
            return fromCondition;
        }

        fromCondition.put("entryId", "");
        fromCondition.put("taxId", "");
        fromCondition.put("billNo", "");
        fromCondition.put("contrNo", "");
        fromCondition.put("ownerName", "");
        if ("processing".equals(task.getStatusType())) {
            fromCondition.put("tradeName", "");
            fromCondition.put("agentName", "");
            fromCondition.put("taxType", "");
            fromCondition.put("declPort", "");
            fromCondition.put("transStatus", "");
            fromCondition.put("protocolNo", "");
            fromCondition.put("handOrgName", "");
        } else {
            fromCondition.put("tradeName", "");
            fromCondition.put("taxType", "");
            fromCondition.put("declPort", "");
            fromCondition.put("handOrgName", "");
            fromCondition.put("protocolNo", "");
        }
        fromCondition.put("extendField1", "");
        fromCondition.put(task.getDateStartField(), startDate);
        fromCondition.put(task.getDateEndField(), endDate);
        fromCondition.put("extendField3", task.getExtendField3());
        fromCondition.put("isNeedCount", "1");
        return fromCondition;
    }

    public static String buildTaxRequestUrl(TaxQueryTask task, JSONObject fromCondition, long timestamp) {
        return buildTaxRequestUrl(task, fromCondition, timestamp, TAX_PAGE_SIZE, 0);
    }

    public static String buildTaxRequestUrl(TaxQueryTask task, JSONObject fromCondition, long timestamp,
                                            int limit, int offset) {
        try {
            return "https://swapp.singlewindow.cn/splserver/spl/epiTaxOptimize/"
                    + task.getSourceUrl()
                    + "?limit=" + limit + "&offset=" + offset + "&fromCondition="
                    + URLEncoder.encode(fromCondition.toJSONString(), "UTF-8")
                    + "&_=" + timestamp;
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 should always be available", e);
        }
    }

    public static String buildTaxDetailRequestUrl(String taxHeadSeqNo, long timestamp, int limit, int offset) {
        return "https://swapp.singlewindow.cn/splserver/spl/epiTax/queryTaxDetailByExpAndPage"
                + "?limit=" + limit
                + "&offset=" + offset
                + "&taxHeadSeqNo=" + taxHeadSeqNo
                + "&_=" + timestamp;
    }

    public static String buildTaxCategoryRequestUrl(String swTaxId, long timestamp, int limit, int offset) {
        return "https://swapp.singlewindow.cn/splserver/spl/epiTaxOptimize/querySwHisEpiTaxcatgRecodes"
                + "?limit=" + limit
                + "&offset=" + offset
                + "&swTaxId=" + swTaxId
                + "&_=" + timestamp;
    }

    public static String buildTaxSubRequestUrl(String swTaxId, String txcatgId, long timestamp, int limit, int offset) {
        return "https://swapp.singlewindow.cn/splserver/spl/epiTaxOptimize/querySwHisEpiTaxSubRecodes"
                + "?limit=" + limit
                + "&offset=" + offset
                + "&swTaxId=" + swTaxId
                + "&txcatgId=" + txcatgId
                + "&_=" + timestamp;
    }

    public static String buildSnapshotFileName(String company, LocalDateTime timestamp) {
        return "tax-sync-" + company + "-" + timestamp.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".json";
    }

    public static JSONObject buildResponseEnvelope(String company, String startDate, String endDate,
                                                   List<TaxQueryItemResult> items, boolean fileSaved,
                                                   String filePath) {
        JSONObject response = new JSONObject();
        JSONObject dateRange = new JSONObject();
        dateRange.put("startDate", startDate);
        dateRange.put("endDate", endDate);
        response.put("company", company);
        response.put("dateRange", dateRange);

        List<JSONObject> itemList = new ArrayList<JSONObject>();
        List<String> errors = new ArrayList<String>();
        for (TaxQueryItemResult item : items) {
            JSONObject itemJson = new JSONObject();
            itemJson.put("extendField3", item.getExtendField3());
            itemJson.put("taxCategoryName", item.getTaxCategoryName());
            itemJson.put("statusType", item.getStatusType());
            itemJson.put("statusName", item.getStatusName());
            itemJson.put("sourceUrl", item.getSourceUrl());
            itemJson.put("dateFieldStart", item.getDateFieldStart());
            itemJson.put("dateFieldEnd", item.getDateFieldEnd());
            itemJson.put("data", item.getData());
            itemJson.put("error", item.getError());
            itemList.add(itemJson);
            if (StringUtils.isNotBlank(item.getError())) {
                errors.add(item.getError());
            }
        }

        response.put("items", itemList);
        response.put("fileSaved", fileSaved);
        response.put("filePath", filePath);
        response.put("success", !itemList.isEmpty());
        response.put("message", errors.isEmpty() ? "success" : "partial success");
        response.put("errors", errors);
        return response;
    }

    private static void addTasks(List<TaxQueryTask> tasks, String extendField3, String taxCategoryName) {
        tasks.add(createTask(extendField3, taxCategoryName, "unpaid", "未支付",
                "queryCusEpiTaxRecodes", "genDateStart", "genDateEnd"));
        tasks.add(createTask(extendField3, taxCategoryName, "paid", "已支付",
                "querySwHisEpiTaxSuccessRecodes", "dealTimeStart", "dealTimeEnd"));
    }

    private static TaxQueryTask createTask(String extendField3, String taxCategoryName, String statusType,
                                           String statusName, String sourceUrl, String dateStartField,
                                           String dateEndField) {
        TaxQueryTask task = new TaxQueryTask();
        task.setExtendField3(extendField3);
        task.setTaxCategoryName(taxCategoryName);
        task.setStatusType(statusType);
        task.setStatusName(statusName);
        task.setSourceUrl(sourceUrl);
        task.setDateStartField(dateStartField);
        task.setDateEndField(dateEndField);
        return task;
    }
}
