package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightPort;
import org.jeecg.modules.freight.mapper.FreightPortMapper;
import org.jeecg.modules.freight.service.IFreightPortService;
import org.springframework.stereotype.Service;

@Service
public class FreightPortServiceImpl extends ServiceImpl<FreightPortMapper, FreightPort> implements IFreightPortService {
}
