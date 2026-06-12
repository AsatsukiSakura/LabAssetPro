package app.entity;

import app.common.enums.RentStatus;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rent_record")
public class RentRecord extends BaseEntity {
    private Long userId;
    private Long providerId;
    private Long deviceId;
    private String deviceName;
    private String projectId;
    private Double fundFee;
    private Double compensationFee;
    private LocalDateTime renewEndTime;
    private String renewReason;
    private String applyReason;
    private String auditRemark;
    private String assetRemark;
    private String compensationRemark;
    private Integer renewCount;
    private LocalDateTime rentTime;
    private LocalDateTime expectedReturnTime;
    private LocalDateTime returnTime;
    private RentStatus status;

    @Version
    private Integer version;
}