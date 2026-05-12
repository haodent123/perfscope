package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.mapper.FreightIndexMapper;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.stereotype.Service;

import java.util.Date;

@Slf4j
@Service
public class FreightIndexServiceImpl extends ServiceImpl<FreightIndexMapper, FreightIndex> implements IFreightIndexService {

    @Override
    public boolean exists(String indexName, String indexCode, Date indexDate) {
        return baseMapper.existsByIndexAndDate(indexName, indexCode, indexDate) > 0;
    }

    @Override
    public boolean saveIfNotExists(FreightIndex entity) {
        if (exists(entity.getIndexName(), entity.getIndexCode(), entity.getIndexDate())) {
            log.debug("数据已存在，跳过: {} {} {}", entity.getIndexName(), entity.getIndexCode(), entity.getIndexDate());
            return false;
        }
        return save(entity);
    }
}
