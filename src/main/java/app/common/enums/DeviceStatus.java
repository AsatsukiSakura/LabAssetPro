// app/common/enums/DeviceStatus.java
package app.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum DeviceStatus {
    NORMAL("NORMAL", "正常可用"),  // 相当于原来的 isShareable = 1 且未借出
    PRIVATE("PRIVATE", "暂不借出"), // 相当于原来的 isShareable = 0
    RENTING("RENTING", "借用中"),  // 被借走，物理上不在原位
    LOST("LOST", "已丢失");        // 挂失/彻底丢失

    @EnumValue
    @JsonValue
    private final String code;
    private final String desc;

    DeviceStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}