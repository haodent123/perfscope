package org.jeecg.modules.demo.rpa.service.tax;

import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class TaxDataSupport {
    private TaxDataSupport() {
    }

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
        try {
            return "https://swapp.singlewindow.cn/splserver/spl/epiTaxOptimize/"
                    + task.getSourceUrl()
                    + "?limit=50&offset=0&fromCondition="
                    + URLEncoder.encode(fromCondition.toJSONString(), "UTF-8")
                    + "&_=" + timestamp;
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 should always be available", e);
        }
    }

    private static void addTasks(List<TaxQueryTask> tasks, String extendField3, String taxCategoryName) {
        tasks.add(createTask(extendField3, taxCategoryName, "unpaid", "未支付",
                "queryCusEpiTaxRecodes", "genDateStart", "genDateEnd"));
        tasks.add(createTask(extendField3, taxCategoryName, "processing", "支付处理中",
                "querySwEpiTaxPreocessRecodes", "updateTimeStart", "updateTimeEnd"));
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
