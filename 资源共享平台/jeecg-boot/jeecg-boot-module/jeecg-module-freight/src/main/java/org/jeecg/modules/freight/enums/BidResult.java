package org.jeecg.modules.freight.enums;

import lombok.Getter;

@Getter
public enum BidResult {
    LOSE(0, "未中"),
    WIN(1, "已中");

    private final int code;
    private final String desc;

    BidResult(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
