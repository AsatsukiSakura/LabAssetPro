package app.model.vo;

import app.common.enums.PurchaseStatus;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PurchaseApplyVO {
    @ExcelProperty("单据编号")
    private Long id;
    @ExcelIgnore
    private Long userId;
    @ExcelProperty("申购人姓名")
    private String username;
    @ExcelProperty("申购人信用积分")
    private Integer userPoints;
    @ExcelProperty("拟购设备名称")
    private String deviceName;
    @ExcelProperty("申购金额(元)")
    private Double price;
    @ExcelProperty("科研项目编号")
    private String projectId;
    @ExcelProperty("申购理由")
    private String applyReason;
    @ExcelProperty("审批意见")
    private String auditRemark;
    @ExcelIgnore
    private PurchaseStatus status;
    @ExcelProperty("当前状态")
    private String statusDesc;
    @ExcelIgnore
    private LocalDateTime createTime;
    @ExcelProperty("申购提交时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime applyTime; // 替代原有的 getApplyTime()
}