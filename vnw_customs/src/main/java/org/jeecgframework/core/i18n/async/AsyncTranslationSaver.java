package org.jeecgframework.core.i18n.async;

import org.apache.log4j.Logger;
import org.jeecgframework.core.util.StringUtil;
import org.jeecgframework.web.system.pojo.base.MutiLangEntity;
import org.jeecgframework.web.system.service.MutiLangServiceI;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class AsyncTranslationSaver {

    private static final Logger logger = Logger.getLogger(AsyncTranslationSaver.class);
    private static final int BATCH_SIZE = 100;

    private BlockingQueue<MutiLangEntity> pendingQueue = new LinkedBlockingQueue<>();

    @Autowired
    private MutiLangServiceI mutiLangService;

    public void add(String langKey, String langContext, String langCode) {
        if (StringUtil.isEmpty(langKey) || StringUtil.isEmpty(langContext)) {
            return;
        }

        MutiLangEntity entity = new MutiLangEntity();
        entity.setId(UUID.randomUUID().toString().replaceAll("-", ""));
        entity.setLangKey(langKey);
        entity.setLangContext(langContext);
        entity.setLangCode(langCode);
        entity.setCreateDate(new Date());
        entity.setCreateBy("system");
        entity.setCreateName("system");
        entity.setUpdateDate(new Date());
        entity.setUpdateBy("system");
        entity.setUpdateName("system");

        pendingQueue.offer(entity);
    }

    @Scheduled(fixedDelay = 5000)
    public void batchSave() {
        List<MutiLangEntity> batch = new ArrayList<>();
        pendingQueue.drainTo(batch, BATCH_SIZE);

        if (batch.isEmpty()) {
            return;
        }

        try {
            for (MutiLangEntity entity : batch) {
                mutiLangService.putMutiLang(entity.getLangKey(), entity.getLangCode(), entity.getLangContext());
            }
            logger.info("Batch saved " + batch.size() + " translation entries");
        } catch (Exception e) {
            logger.error("Failed to batch save translations", e);
            for (MutiLangEntity entity : batch) {
                pendingQueue.offer(entity);
            }
        }
    }
}
