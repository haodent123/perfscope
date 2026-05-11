package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightRoute;
import org.jeecg.modules.freight.mapper.FreightRouteMapper;
import org.jeecg.modules.freight.service.IFreightRouteService;
import org.springframework.stereotype.Service;

@Service
public class FreightRouteServiceImpl extends ServiceImpl<FreightRouteMapper, FreightRoute> implements IFreightRouteService {
}
