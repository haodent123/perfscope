package org.jeecg.modules.demo.rpa.service.tax;

import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;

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
