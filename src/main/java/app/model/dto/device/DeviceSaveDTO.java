package app.model.dto.device;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeviceSaveDTO {
    private Long id;

    @NotBlank(message = "设备名称不能为空")
    private String name;

    @NotBlank(message = "设备型号不能为空")
    private String model;

    @NotBlank(message = "存放地点不能为空")
    private String location;

    private String qrCode;

    @NotNull(message = "设备原值不能为空")
    @Min(value = 0, message = "设备原值不能为负数")
    private Double price;

    private String description;
    private String imageUrl;

    @Min(value = 0, message = "日租金不能为负数")
    private Double dailyRent = 0.0;

    @Min(value = 0, message = "最低起租价不能为负数")
    private Double minRent = 0.0;
}