package app.model.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserActivateDTO {

    @NotBlank(message = "新密码不能为空")
    private String newPassword;

    @NotBlank(message = "密保邮箱不能为空")
    private String email;

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    @NotBlank(message = "手机号不能为空")
    private String phone;
}