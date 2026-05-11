package org.jeecg.modules.freight.enums;

import lombok.Getter;

@Getter
public enum IndexType {
    SCFI("SCFI", "上海出口集装箱运价指数"),
    CCFI("CCFI", "中国出口集装箱运价指数"),
    NCFI("NCFI", "宁波出口集装箱运价指数"),
    BDI("BDI", "波罗的海干散货指数");

    private final String code;
    private final String desc;

    IndexType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
