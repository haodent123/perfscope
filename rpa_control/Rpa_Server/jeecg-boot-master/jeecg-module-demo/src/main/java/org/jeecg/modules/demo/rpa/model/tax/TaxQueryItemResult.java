package org.jeecg.modules.demo.rpa.model.tax;

import com.alibaba.fastjson.JSONObject;

public class TaxQueryItemResult {
    private String extendField3;
    private String taxCategoryName;
    private String statusType;
    private String statusName;
    private String sourceUrl;
    private String dateFieldStart;
    private String dateFieldEnd;
    private JSONObject data;
    private String error;

    public String getExtendField3() {
        return extendField3;
    }

    public void setExtendField3(String extendField3) {
        this.extendField3 = extendField3;
    }

    public String getTaxCategoryName() {
        return taxCategoryName;
    }

    public void setTaxCategoryName(String taxCategoryName) {
        this.taxCategoryName = taxCategoryName;
    }

    public String getStatusType() {
        return statusType;
    }

    public void setStatusType(String statusType) {
        this.statusType = statusType;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getDateFieldStart() {
        return dateFieldStart;
    }

    public void setDateFieldStart(String dateFieldStart) {
        this.dateFieldStart = dateFieldStart;
    }

    public String getDateFieldEnd() {
        return dateFieldEnd;
    }

    public void setDateFieldEnd(String dateFieldEnd) {
        this.dateFieldEnd = dateFieldEnd;
    }

    public JSONObject getData() {
        return data;
    }

    public void setData(JSONObject data) {
        this.data = data;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
