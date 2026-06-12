package app.entity;

import app.common.enums.DeviceStatus;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device")
public class Device extends BaseEntity {
    private String qrCode;
    private Long ownerId;
    private String ownerName;
    private String location;
    private String name;
    private String model;
    private Double price;
    // 引入刚刚定义的枚举
    private DeviceStatus status;
    private String description;
    private String imageUrl;
    private Double dailyRent;
    private Double minRent;
    @Version
    private Integer version;
}