package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightImportLog;
import org.jeecg.modules.freight.mapper.FreightImportLogMapper;
import org.jeecg.modules.freight.service.IFreightImportLogService;
import org.springframework.stereotype.Service;

@Service
public class FreightImportLogServiceImpl extends ServiceImpl<FreightImportLogMapper, FreightImportLog> implements IFreightImportLogService {
}
