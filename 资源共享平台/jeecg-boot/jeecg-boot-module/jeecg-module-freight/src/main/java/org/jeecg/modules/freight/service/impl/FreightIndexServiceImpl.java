package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.mapper.FreightIndexMapper;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.stereotype.Service;

@Service
public class FreightIndexServiceImpl extends ServiceImpl<FreightIndexMapper, FreightIndex> implements IFreightIndexService {
}
