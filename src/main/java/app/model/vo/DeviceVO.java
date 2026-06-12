package app.model.vo;

import app.common.enums.DeviceStatus;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DeviceVO {
    @ExcelProperty("设备ID")
    private Long id;
    @ExcelProperty("一物一码(UID)")
    private String qrCode;
    @ExcelIgnore
    private Long ownerId;
    @ExcelProperty("所属教师")
    private String ownerName;
    @ExcelProperty("存放位置")
    private String location;
    @ExcelProperty("设备名称")
    private String name;
    @ExcelProperty("型号规格")
    private String model;
    @ExcelProperty("设备原值(元)")
    private Double price;
    @ExcelIgnore
    private DeviceStatus status;
    @ExcelProperty("当前状态")
    private String statusDesc;
    @ExcelProperty("设备描述")
    private String description;
    @ExcelIgnore
    private String imageUrl;
    @ExcelProperty("参考日租(元)")
    private Double dailyRent;
    @ExcelProperty("起租底价(元)")
    private Double minRent;
    @ExcelProperty("录入时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}