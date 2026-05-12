package org.jeecg.modules.freight.service;

import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;

import java.util.List;

public interface IFreightAnalysisService {
    List<FreightTrend3VO> queryTrend3(TrendQueryDTO query);
    FreightTrend4VO queryTrend4(TrendQueryDTO query);
}
