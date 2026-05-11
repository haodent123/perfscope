package org.jeecg.modules.freight.enums;

import lombok.Getter;

@Getter
public enum TransportType {
    CONTAINER("CONTAINER", "集装箱"),
    BULK("BULK", "干散货");

    private final String code;
    private final String desc;

    TransportType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
