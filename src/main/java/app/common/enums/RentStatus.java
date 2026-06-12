package app.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum RentStatus {
    PENDING_OWNER("PENDING_BORROW", "请求待出借人批复"),
    PENDING_ASSET_APPROVE("PENDING_ASSET_APPROVE", "待资产处终审"),

    WAITING_START("WAITING_START", "已获批待起租"),

    RENTING("RENTING", "共享协作中"),
    RETURNED("RETURNED", "已归还结账"),
    OVERDUE("OVERDUE", "逾期计罚中"),
    DAMAGED("DAMAGED", "已损坏待定损"),
    LOST("LOST", "已挂失待处理"),
    COMPENSATED("COMPENSATED", "遗失赔偿已结案"),
    REJECTED("REJECTED", "审批已拒绝"),
    ASSET_REJECTED("ASSET_REJECTED", "资产处终审驳回"),
    CANCELED("CANCELED", "已主动撤回");

    @EnumValue
    @JsonValue
    private final String code;
    private final String desc;

    RentStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public boolean canTransitionTo(RentStatus next) {
        switch (this) {
            case PENDING_OWNER:
                return next == PENDING_ASSET_APPROVE || next == REJECTED || next == CANCELED;
            case PENDING_ASSET_APPROVE:
                return next == RENTING || next == WAITING_START || next == ASSET_REJECTED || next == CANCELED;
            case WAITING_START:
                return next == RENTING || next == CANCELED;
            case RENTING:
                return next == RETURNED || next == OVERDUE || next == LOST || next == DAMAGED;
            case OVERDUE:
                return next == RETURNED || next == LOST || next == RENTING || next == DAMAGED;
            case LOST:
            case DAMAGED:
                return next == COMPENSATED;
            default:
                return false;
        }
    }
}