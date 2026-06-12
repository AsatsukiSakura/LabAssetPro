package app.model.dto.rent;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RecordIdDTO {
    @NotNull(message = "业务记录ID不能为空")
    private Long recordId;
}