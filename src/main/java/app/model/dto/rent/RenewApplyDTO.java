package app.model.dto.rent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RenewApplyDTO {
    @NotNull(message = "记录ID不能为空")
    private Long recordId;

    @NotBlank(message = "续借结束日期不能为空")
    private String endDate;

    @NotBlank(message = "续借理由不能为空")
    private String reason;
}