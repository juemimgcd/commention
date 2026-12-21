package com.hmdp.dto;

import cn.hutool.core.util.StrUtil;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ShopUpdateDTO {
    @NotNull @Positive
    private Long id;
    @Size(max = 128)
    private String name;
    @Positive
    private Long typeId;
    @Size(max = 1024)
    private String images;
    @Size(max = 128)
    private String area;
    @Size(max = 255)
    private String address;
    private Double x;
    private Double y;
    @PositiveOrZero
    private Long avgPrice;
    @Size(max = 32)
    private String openHours;

    @AssertTrue(message = "店名、图片和地址不能只含空白")
    public boolean isRequiredTextValid() {
        return (name == null || StrUtil.isNotBlank(name))
                && (images == null || StrUtil.isNotBlank(images))
                && (address == null || StrUtil.isNotBlank(address));
    }

    @AssertTrue(message = "请至少提交一项变更")
    public boolean isChangePresent() {
        return name != null || typeId != null || images != null || area != null || address != null
                || x != null || y != null || avgPrice != null || openHours != null;
    }
}