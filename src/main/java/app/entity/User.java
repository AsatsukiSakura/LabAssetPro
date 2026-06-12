package app.entity;

import app.common.enums.NotifyType;
import app.common.enums.UserRole;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user")
public class User extends BaseEntity {
    private String username;
    private String password;
    private UserRole role;
    private String realName;
    private String phone;
    private String email;
    private String qq;
    private NotifyType notifyType;
    private Integer points;
    private Integer status;

    @Version
    private Integer version;
}