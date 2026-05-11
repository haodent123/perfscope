package org.jeecg.modules.freight.enums;

import lombok.Getter;

@Getter
public enum CollectType {
    API("API", "API接口"),
    SPIDER("SPIDER", "爬虫"),
    FILE("FILE", "文件"),
    MANUAL("MANUAL", "手工录入");

    private final String code;
    private final String desc;

    CollectType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
