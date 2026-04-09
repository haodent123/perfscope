package org.jeecg.modules.demo.rpa.model.tax;

public class TaxDateRange {
    private String startDate;
    private String endDate;

    public TaxDateRange() {
    }

    public TaxDateRange(String startDate, String endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}
