package org.jeecg.modules.freight.service;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.web.multipart.MultipartFile;

public interface IFreightImportService {
    FreightImportPreviewVO previewQuoteExcel(MultipartFile file);
    Result<?> confirmImportQuote(String importId);
}
