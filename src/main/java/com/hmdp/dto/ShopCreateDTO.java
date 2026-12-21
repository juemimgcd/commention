package com.hmdp.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ShopCreateDTO {
    @NotBlank @Size(max = 128)
    private String name;
    @NotNull @Positive
    private Long typeId;
    @NotBlank @Size(max = 1024)
    private String images;
    @Size(max = 128)
    private String area;
    @NotBlank @Size(max = 255)
    private String address;
    @NotNull
    private Double x;
    @NotNull
    private Double y;
    @PositiveOrZero
    private Long avgPrice;
    @Size(max = 32)
    private String openHours;
}