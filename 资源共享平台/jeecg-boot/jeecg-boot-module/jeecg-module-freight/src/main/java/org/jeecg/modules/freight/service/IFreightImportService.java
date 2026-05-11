package org.jeecg.modules.freight.service;

import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.web.multipart.MultipartFile;

public interface IFreightImportService {
    FreightImportPreviewVO previewQuoteExcel(MultipartFile file);
    boolean confirmImportQuote(MultipartFile file, String importId);
}
