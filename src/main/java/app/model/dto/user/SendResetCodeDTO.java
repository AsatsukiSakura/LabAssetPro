package app.model.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SendResetCodeDTO {
    @NotBlank(message = "用户名不能为空")
    private String username;
}
