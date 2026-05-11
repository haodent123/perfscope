package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightCustomer;
import org.jeecg.modules.freight.mapper.FreightCustomerMapper;
import org.jeecg.modules.freight.service.IFreightCustomerService;
import org.springframework.stereotype.Service;

@Service
public class FreightCustomerServiceImpl extends ServiceImpl<FreightCustomerMapper, FreightCustomer> implements IFreightCustomerService {
}
