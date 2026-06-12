package app.model.dto.user;

import app.common.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminAddUserDTO {

    @NotBlank(message = "登录账号不能为空")
    private String username;

    @NotNull(message = "必须指定用户角色")
    private UserRole role;

    private String realName;
    private String phone;
    private String email;
}