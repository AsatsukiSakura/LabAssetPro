package app.entity;

import app.common.enums.PurchaseStatus;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("purchase_apply")
public class PurchaseApply extends BaseEntity {
    private Long userId;
    private String deviceName;
    private Double price;
    private String projectId;
    private String applyReason;
    private String auditRemark;
    private PurchaseStatus status;

    @Version
    private Integer version;
}