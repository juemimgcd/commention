package com.hmdp.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class VoucherFormDTO {
    @NotNull @Positive
    private Long shopId;
    @NotBlank @Size(max = 255)
    private String title;
    @Size(max = 255)
    private String subTitle;
    @Size(max = 1024)
    private String rules;
    @NotNull @PositiveOrZero
    private Long payValue; // 分
    @NotNull @Positive
    private Long actualValue; // 分
    @Min(1) @Max(3)
    private Integer status;
}