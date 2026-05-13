package org.jeecg.modules.freight.service;

import org.jeecg.common.api.vo.Result;

public interface IFreightCollectionService {
    void runDailyCollection();

    /**
     * 手动触发指定指数的采集
     * @param indexName 指数名称 (CCFI/SCFI/NCFI/FBX)
     * @return 采集结果
     */
    Result<String> triggerCollection(String indexName);
}
