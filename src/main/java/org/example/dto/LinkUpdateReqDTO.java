package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Date;

/**
 * 修改短链的请求体。
 * 注意：这一版不允许改 gid（换分组）。gid 是 t_link 的分片键，
 * 换分组 = 数据要从一张分表搬到另一张分表，后面单独做。
 */
@Data
public class LinkUpdateReqDTO {
    @NotBlank
    private String gid;            // 短链当前所在分组（用来定位分表 + 校验归属）
    @NotBlank
    private String fullShortUrl;   // 要改哪条短链，如 nurl.ink/3cZf2a
    @NotBlank
    private String originUrl;      // 新的原始长链接
    private Integer enableStatus;  // 0 启用 1 停用，不传就不改
    private Integer validDateType; // 0 永久 1 自定义
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date validDate;
    private String describe;
}
