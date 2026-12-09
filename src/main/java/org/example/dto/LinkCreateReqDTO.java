package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Date;

@Data
public class LinkCreateReqDTO {
    @NotBlank
    private String originUrl;   // 长链接
    @NotBlank private String gid;         // 放到哪个分组
    private Integer validDateType;        // 0 永久 1 自定义
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date validDate;
    private String describe;
}
