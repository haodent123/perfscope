package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.freight.entity.FreightIndex;

import java.util.Date;

public interface IFreightIndexService extends IService<FreightIndex> {

    boolean exists(String indexName, String indexCode, Date indexDate);

    boolean saveIfNotExists(FreightIndex entity);
}
