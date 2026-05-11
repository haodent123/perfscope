package org.jeecg.modules.freight.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.mapper.FreightQuoteHistoryMapper;
import org.jeecg.modules.freight.service.IFreightImportService;
import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class FreightImportServiceImpl implements IFreightImportService {

    @Autowired
    private FreightQuoteHistoryMapper quoteMapper;

    @Override
    public FreightImportPreviewVO previewQuoteExcel(MultipartFile file) {
        FreightImportPreviewVO result = new FreightImportPreviewVO();
        result.setTotalRows(0);
        result.setValidRows(0);
        result.setInvalidRows(0);
        result.setPreviewData(new ArrayList<>());
        result.setWarnings(new ArrayList<>());
        return result;
    }

    @Override
    public boolean confirmImportQuote(MultipartFile file, String importId) {
        return true;
    }
}
