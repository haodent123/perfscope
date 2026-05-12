package org.jeecg.modules.freight.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class FreightImportPreviewVO {
    private int totalRows;
    private int validRows;
    private int invalidRows;
    private List<Map<String, Object>> previewData;
    private List<String> warnings;
    private String importId;
}
