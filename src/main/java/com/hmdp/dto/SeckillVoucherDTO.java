package com.hmdp.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SeckillVoucherDTO extends VoucherFormDTO {
    @NotNull @PositiveOrZero
    private Integer stock;
    @NotNull
    private LocalDateTime beginTime;
    @NotNull
    private LocalDateTime endTime;
}