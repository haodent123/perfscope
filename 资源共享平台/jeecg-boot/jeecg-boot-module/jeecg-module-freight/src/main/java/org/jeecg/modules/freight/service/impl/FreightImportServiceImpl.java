package org.jeecg.modules.freight.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.mapper.FreightQuoteHistoryMapper;
import org.jeecg.modules.freight.service.IFreightImportService;
import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.jeecg.common.exception.JeecgBootException;

@Slf4j
@Service
public class FreightImportServiceImpl implements IFreightImportService {

    @Autowired
    private FreightQuoteHistoryMapper quoteMapper;

    @Override
    public FreightImportPreviewVO previewQuoteExcel(MultipartFile file) {
        log.warn("【freight】历史报价批量导入预览功能尚未实现");
        throw new JeecgBootException("历史报价批量导入功能开发中，请稍后重试");
    }

    @Override
    public boolean confirmImportQuote(MultipartFile file, String importId) {
        log.warn("【freight】历史报价批量导入确认功能尚未实现");
        throw new JeecgBootException("历史报价批量导入功能开发中，请稍后重试");
    }
}
