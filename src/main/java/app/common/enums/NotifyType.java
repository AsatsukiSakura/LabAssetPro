package app.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum NotifyType {
    EMAIL(0, "邮件通知"),
    SMS(1, "短信通知"),
    WECHAT(2, "微信通知");

    @EnumValue
    @JsonValue
    private final int code;
    private final String desc;

    NotifyType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
