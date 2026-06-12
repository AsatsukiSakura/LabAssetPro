package app.model.vo;

import app.common.enums.RentStatus;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class RentRecordVO {

    @ExcelProperty("单据编号")
    private Long id;

    @ExcelIgnore // 内部ID，不给用户看
    private Long userId;

    @ExcelProperty("借入方姓名")
    private String username;
    @ExcelProperty("借入方信用积分")
    private Integer borrowerPoints;

    @ExcelIgnore
    private Long providerId;

    @ExcelProperty("出借方姓名")
    private String providerName;

    @ExcelIgnore
    private Long deviceId;

    @ExcelProperty("借用设备名称")
    private String deviceName;

    @ExcelProperty("科研项目编号")
    private String projectId;

    @ExcelProperty("核定租金(元)")
    private Double fundFee;

    @ExcelIgnore
    private LocalDateTime renewEndTime;

    @ExcelIgnore
    private String renewReason;

    @ExcelIgnore
    private Integer renewCount;

    @ExcelProperty("借用事由")
    private String applyReason;

    @ExcelIgnore
    private String auditRemark;

    @ExcelIgnore
    private String assetRemark;

    @ExcelIgnore
    private String compensationRemark;

    @ExcelProperty("赔偿金额(元)")
    private Double compensationFee;

    @ExcelProperty("起租时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss") // 自动格式化时间
    private LocalDateTime rentTime;

    @ExcelProperty("应还时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expectedReturnTime;

    @ExcelProperty("实际归还时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime returnTime;

    @ExcelProperty("单据创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelIgnore // 忽略英文枚举
    private RentStatus status;

    @ExcelProperty("当前状态") // 导出给财务看这个中文状态
    private String statusDesc;
}