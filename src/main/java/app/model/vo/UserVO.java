package app.model.vo;

import app.common.enums.NotifyType;
import app.common.enums.UserRole;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserVO {
    @ExcelProperty("用户ID")
    private Long id;
    @ExcelProperty("工号/账号")
    private String username;
    @ExcelIgnore
    private UserRole role;
    @ExcelProperty("所属角色")
    private String roleDesc;
    @ExcelProperty("真实姓名")
    private String realName;
    @ExcelProperty("联系电话")
    private String phone;
    @ExcelProperty("密保邮箱")
    private String email;
    @ExcelIgnore
    private String qq;
    @ExcelIgnore
    private NotifyType notifyType;
    @ExcelProperty("可用科研积分")
    private Integer points;
    @ExcelIgnore
    private Integer status;
    @ExcelProperty("账号状态")
    private String statusDesc;
    @ExcelProperty("注册时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}