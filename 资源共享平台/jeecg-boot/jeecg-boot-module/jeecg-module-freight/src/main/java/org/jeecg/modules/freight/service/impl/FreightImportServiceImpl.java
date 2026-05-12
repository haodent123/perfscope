package org.jeecg.modules.freight.service.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.jeecgframework.poi.excel.ExcelImportUtil;
import org.jeecgframework.poi.excel.entity.ImportParams;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.service.IFreightImportService;
import org.jeecg.modules.freight.service.IFreightQuoteHistoryService;
import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class FreightImportServiceImpl implements IFreightImportService {

    @Autowired
    private IFreightQuoteHistoryService quoteHistoryService;

    private final Cache<String, List<FreightQuoteHistory>> previewCache =
        Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .build();

    @Override
    public FreightImportPreviewVO previewQuoteExcel(MultipartFile file) {
        FreightImportPreviewVO result = new FreightImportPreviewVO();
        List<Map<String, Object>> previewData = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        try {
            ImportParams params = new ImportParams();
            params.setTitleRows(0);
            params.setHeadRows(1);
            List<FreightQuoteHistory> list = ExcelImportUtil.importExcel(file.getInputStream(), FreightQuoteHistory.class, params);

            int validRows = 0;
            int invalidRows = 0;
            List<FreightQuoteHistory> validList = new ArrayList<>();

            for (int i = 0; i < list.size(); i++) {
                FreightQuoteHistory item = list.get(i);
                List<String> errors = validateRow(item);

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("customerName", item.getCustomerName());
                row.put("routeCode", item.getRouteCode());
                row.put("costPrice", item.getCostPrice());
                row.put("quotePrice", item.getQuotePrice());
                row.put("bidResult", item.getBidResult());
                row.put("bidDate", item.getBidDate());
                row.put("valid", errors.isEmpty());
                previewData.add(row);

                if (errors.isEmpty()) {
                    validRows++;
                    validList.add(item);
                } else {
                    invalidRows++;
                    warnings.add("第" + (i + 2) + "行: " + String.join(", ", errors));
                }
            }

            result.setTotalRows(list.size());
            result.setValidRows(validRows);
            result.setInvalidRows(invalidRows);
            result.setPreviewData(previewData);
            result.setWarnings(warnings);

            if (!validList.isEmpty()) {
                String importId = "quote_" + System.currentTimeMillis();
                result.setImportId(importId);
                previewCache.put(importId, validList);
            }

        } catch (Exception e) {
            log.error("Excel预览解析失败", e);
            warnings.add("解析异常: " + e.getMessage());
            result.setTotalRows(0);
            result.setValidRows(0);
            result.setInvalidRows(0);
            result.setPreviewData(previewData);
            result.setWarnings(warnings);
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> confirmImportQuote(String importId) {
        List<FreightQuoteHistory> list = previewCache.getIfPresent(importId);
        previewCache.invalidate(importId);
        if (list == null || list.isEmpty()) {
            return Result.error("预览数据已过期或不存在，请重新上传预览");
        }
        try {
            quoteHistoryService.saveBatch(list);
            log.info("历史报价批量导入成功，共{}条", list.size());
            return Result.ok("导入成功，共" + list.size() + "条数据");
        } catch (Exception e) {
            log.error("历史报价批量导入失败", e);
            throw new RuntimeException("导入失败: " + e.getMessage(), e);
        }
    }

    private List<String> validateRow(FreightQuoteHistory item) {
        List<String> errors = new ArrayList<>();
        if (isEmpty(item.getCustomerName())) {
            errors.add("客户名称不能为空");
        }
        if (isEmpty(item.getRouteCode())) {
            errors.add("航线编码不能为空");
        }
        if (item.getCostPrice() == null || item.getCostPrice().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("成本价不合法");
        }
        if (item.getQuotePrice() == null || item.getQuotePrice().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("报价不合法");
        }
        return errors;
    }

    private boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }
}
