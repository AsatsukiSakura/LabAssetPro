package app.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum UserRole {
    SYS_ADMIN("SYS_ADMIN", "系统管理员"),
    ASSET_ADMIN("ASSET_ADMIN", "资产处审批员"),
    TEACHER("TEACHER", "教师");

    @EnumValue
    @JsonValue
    private final String code;
    private final String desc;

    UserRole(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}