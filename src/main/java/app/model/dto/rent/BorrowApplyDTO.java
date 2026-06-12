package app.model.dto.rent;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BorrowApplyDTO {
    @NotNull(message = "设备ID不能为空")
    private Long deviceId;

    @NotBlank(message = "借用起始日期不能为空")
    private String startDate;

    @NotBlank(message = "借用结束日期不能为空")
    private String endDate;

    @NotBlank(message = "借用理由不能为空")
    private String reason;

    private String projectId;

    @Min(value = 0, message = "出价经费不能为负数")
    private Double fundFee = 0.0;
}