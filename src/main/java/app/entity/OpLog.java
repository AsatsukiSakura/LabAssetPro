package app.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("op_log")
public class OpLog extends BaseEntity {
    private String operator;
    private String action;
}