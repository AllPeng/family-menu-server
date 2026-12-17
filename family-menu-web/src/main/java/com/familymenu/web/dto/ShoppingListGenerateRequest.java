package com.familymenu.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * 生成采购清单请求。
 */
@Getter
@Setter
public class ShoppingListGenerateRequest {

    @NotNull(message = "采购日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate listDate;
}
