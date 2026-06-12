package app.model.dto.rent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReturnDamageDTO {
    @NotNull(message = "业务记录ID不能为空")
    private Long recordId;

    @NotBlank(message = "必须填写设备损坏情况说明")
    private String damageRemark;
}