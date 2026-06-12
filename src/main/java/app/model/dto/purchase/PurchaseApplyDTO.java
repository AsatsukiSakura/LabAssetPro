package app.model.dto.purchase;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PurchaseApplyDTO {
    @NotBlank(message = "拟购设备名称不能为空")
    private String deviceName;

    @NotBlank(message = "科研项目编号不能为空")
    private String projectId;

    @NotNull(message = "申购金额不能为空")
    @Min(value = 0, message = "申购金额不能为负数")
    private Double price;

    private String remark;
}