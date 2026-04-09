package org.jeecg.modules.demo.rpa.model.tax;

public class TaxDataRequest {
    private String company;
    private String startDate;
    private String endDate;
    private Boolean saveFile;

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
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

    public Boolean getSaveFile() {
        return saveFile;
    }

    public void setSaveFile(Boolean saveFile) {
        this.saveFile = saveFile;
    }
}
