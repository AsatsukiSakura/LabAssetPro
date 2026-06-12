package app.model.dto.rent;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AuditDTO {
    @NotNull(message = "业务记录ID不能为空")
    private Long recordId;

    @NotNull(message = "必须明确同意或拒绝")
    private Boolean isAgree;

    private String remark = ""; // 给个默认空字符串防 NPE
}