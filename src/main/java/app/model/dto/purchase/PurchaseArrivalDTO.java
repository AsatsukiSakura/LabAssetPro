package app.model.dto.purchase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PurchaseArrivalDTO {
    @NotNull(message = "申购单ID不能为空")
    private Long id;

    @NotBlank(message = "真实设备名称不能为空")
    private String newName;

    @NotBlank(message = "设备型号不能为空")
    private String model;

    @NotBlank(message = "设备二维码/编号不能为空")
    private String qrCode;

    @NotBlank(message = "存放位置不能为空")
    private String location;

    private String imageUrl;
}