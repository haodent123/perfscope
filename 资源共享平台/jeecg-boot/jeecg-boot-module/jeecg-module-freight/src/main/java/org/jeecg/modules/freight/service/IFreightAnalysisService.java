package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;

import java.util.List;

public interface IFreightAnalysisService {
    List<FreightTrend3VO> queryTrend3(QueryWrapper<FreightIndex> wrapper);
    FreightTrend4VO queryTrend4(QueryWrapper<FreightIndex> indexWrapper, QueryWrapper<FreightQuoteHistory> quoteWrapper, TrendQueryDTO query);
}
