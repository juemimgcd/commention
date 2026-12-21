package com.hmdp.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class BlogCreateDTO {
    @NotNull @Positive
    private Long shopId;
    @NotBlank @Size(max = 255)
    private String title;
    @NotBlank @Size(max = 2048)
    private String images;
    @NotBlank @Size(max = 2048)
    private String content;
}