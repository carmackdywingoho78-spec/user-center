package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.common.Result;
import org.example.dto.LinkCreateReqDTO;
import org.example.dto.LinkCreateRespDTO;
import org.example.dto.LinkUpdateReqDTO;
import org.example.service.LinkService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/short-link/v1/link")
public class LinkController {

    private final LinkService linkService;

    @PostMapping
    public Result<LinkCreateRespDTO> create(@RequestBody @Valid LinkCreateReqDTO req) {
        return Result.success(linkService.createLink(req));
    }

    /** 修改短链：PUT /api/short-link/v1/link */
    @PutMapping
    public Result<Void> update(@RequestBody @Valid LinkUpdateReqDTO req) {
        linkService.updateLink(req);
        return Result.success();
    }

    /** 删除短链：DELETE /api/short-link/v1/link?gid=xxx&fullShortUrl=nurl.ink/3cZf2a */
    @DeleteMapping
    public Result<Void> delete(@RequestParam String gid, @RequestParam String fullShortUrl) {
        linkService.deleteLink(gid, fullShortUrl);
        return Result.success();
    }

}
