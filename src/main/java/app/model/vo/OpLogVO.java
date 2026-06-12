package app.model.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OpLogVO {

    @ExcelProperty("日志ID")
    private Long id;

    @ExcelProperty("操作人")
    private String operator;

    @ExcelProperty("执行动作")
    private String action;

    @ExcelProperty("发生时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}