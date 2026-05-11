package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.mapper.FreightQuoteHistoryMapper;
import org.jeecg.modules.freight.service.IFreightQuoteHistoryService;
import org.springframework.stereotype.Service;

@Service
public class FreightQuoteHistoryServiceImpl extends ServiceImpl<FreightQuoteHistoryMapper, FreightQuoteHistory> implements IFreightQuoteHistoryService {
}
