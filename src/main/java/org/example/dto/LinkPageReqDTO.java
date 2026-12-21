package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 分页查询短链：GET /api/short-link/v1/link/page?gid=xxx&current=1&size=10 */
@Data
public class LinkPageReqDTO {
    @NotBlank(message = "分组标识不能为空")
    private String gid;            // 必传：它是分片键，带上才只查 1 张分表
    private Long current = 1L;     // 第几页，从 1 开始
    private Long size = 10L;       // 每页几条
}
