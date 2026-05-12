package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.mapper.FreightIndexMapper;
import org.jeecg.modules.freight.mapper.FreightQuoteHistoryMapper;
import org.jeecg.modules.freight.service.IFreightAnalysisService;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightAnalysisServiceImpl implements IFreightAnalysisService {

    @Autowired
    private FreightIndexMapper indexMapper;

    @Autowired
    private FreightQuoteHistoryMapper quoteMapper;

    @Override
    public List<FreightTrend3VO> queryTrend3(TrendQueryDTO query) {
        LambdaQueryWrapper<FreightIndex> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(query.getTransportType())) {
            wrapper.eq(FreightIndex::getTransportType, query.getTransportType());
        }
        if (StringUtils.hasText(query.getRouteCode())) {
            wrapper.eq(FreightIndex::getRouteCode, query.getRouteCode());
        }
        if (query.getPeriodStart() != null) {
            wrapper.ge(FreightIndex::getIndexDate, query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            wrapper.le(FreightIndex::getIndexDate, query.getPeriodEnd());
        }

        wrapper.orderByAsc(FreightIndex::getIndexDate);
        List<FreightIndex> list = indexMapper.selectList(wrapper);

        return list.stream().map(item -> {
            FreightTrend3VO vo = new FreightTrend3VO();
            vo.setIndexDate(item.getIndexDate());
            vo.setIndexName(item.getIndexName());
            vo.setIndexValue(item.getIndexValue());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public FreightTrend4VO queryTrend4(TrendQueryDTO query) {
        FreightTrend4VO result = new FreightTrend4VO();

        // 1. 市场趋势线（同trend3）
        List<FreightTrend3VO> trend3 = queryTrend3(query);
        result.setMarketLine(trend3.stream().map(item -> {
            FreightTrend4VO.MarketPoint p = new FreightTrend4VO.MarketPoint();
            p.setDate(item.getIndexDate());
            p.setValue(item.getIndexValue());
            p.setIndexName(item.getIndexName());
            return p;
        }).collect(Collectors.toList()));

        // 2. 历史报价打点
        LambdaQueryWrapper<FreightQuoteHistory> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getTransportType())) {
            wrapper.eq(FreightQuoteHistory::getTransportType, query.getTransportType());
        }
        if (StringUtils.hasText(query.getRouteCode())) {
            wrapper.eq(FreightQuoteHistory::getRouteCode, query.getRouteCode());
        }
        if (query.getPeriodStart() != null) {
            wrapper.ge(FreightQuoteHistory::getPeriodStart, query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            wrapper.le(FreightQuoteHistory::getPeriodEnd, query.getPeriodEnd());
        }

        List<FreightQuoteHistory> quotes = quoteMapper.selectList(wrapper);

        List<FreightTrend4VO.QuotePoint> costPoints = new ArrayList<>();
        List<FreightTrend4VO.QuotePoint> winPoints = new ArrayList<>();
        List<FreightTrend4VO.QuotePoint> losePoints = new ArrayList<>();

        for (FreightQuoteHistory q : quotes) {
            // 成本价打点
            if (q.getCostPrice() != null) {
                FreightTrend4VO.QuotePoint p = new FreightTrend4VO.QuotePoint();
                p.setDate(q.getBidDate());
                p.setValue(q.getCostPrice());
                p.setCustomerName(q.getCustomerName());
                costPoints.add(p);
            }

            // 报价打点（按中标结果分类）
            if (q.getQuotePrice() != null) {
                FreightTrend4VO.QuotePoint p = new FreightTrend4VO.QuotePoint();
                p.setDate(q.getBidDate());
                p.setValue(q.getQuotePrice());
                p.setCustomerName(q.getCustomerName());
                if (q.getBidResult() != null && "1".equals(q.getBidResult().trim())) {
                    winPoints.add(p);
                } else {
                    losePoints.add(p);
                }
            }
        }

        result.setCostPoints(costPoints);
        result.setWinPoints(winPoints);
        result.setLosePoints(losePoints);

        return result;
    }
}
