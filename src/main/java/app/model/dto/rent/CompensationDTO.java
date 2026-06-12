package app.model.dto.rent;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CompensationDTO {
    @NotNull(message = "记录ID不能为空")
    private Long recordId;

    @NotNull(message = "赔偿金额不能为空")
    @Min(value = 0, message = "赔偿金额不能为负数")
    private Double amount;

    // 资产处核定的扣除积分 (默认为0)
    @Min(value = 0, message = "扣除积分不能为负数")
    @Max(value = 80, message = "损坏定损扣分不得超过80分")
    private Integer deductPoints = 0;

    private String remark = "";
}