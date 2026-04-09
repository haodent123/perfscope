package org.jeecg.modules.demo.rpa.service.tax;

import org.jeecg.modules.demo.rpa.model.tax.TaxDataRequest;
import org.jeecg.modules.demo.rpa.model.tax.TaxDateRange;
import org.jeecg.modules.demo.rpa.model.tax.TaxQueryTask;
import org.junit.Test;

import java.time.LocalDate;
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
    public void buildQueryTasks_shouldProduceNineRequests() {
        TaxDataRequest request = new TaxDataRequest();
        request.setCompany("3206980081");

        TaxDateRange range = new TaxDateRange("2026-03-26", "2026-04-10");
        List<TaxQueryTask> tasks = TaxDataSupport.buildQueryTasks(request, range);

        assertEquals(9, tasks.size());
    }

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
}
