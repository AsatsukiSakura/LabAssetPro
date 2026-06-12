package app.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum PurchaseStatus {
    PENDING_AUDIT("PENDING_PURCHASE", "经费申购待批"),
    APPROVED("PURCHASE_APPROVED", "申购已批准(采购中)"),
    ARRIVED("PURCHASE_ARRIVED", "已验收建档"),
    REJECTED("REJECTED", "申购已驳回"),
    CANCELED("CANCELED", "已主动撤回");

    @EnumValue
    @JsonValue
    private final String code;
    private final String desc;

    PurchaseStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
    public boolean canTransitionTo(PurchaseStatus next) {
        switch (this) {
            case PENDING_AUDIT:
                return next == APPROVED || next == REJECTED || next == CANCELED;
            case APPROVED:
                return next == ARRIVED;
            default:
                return false;
        }
    }
}