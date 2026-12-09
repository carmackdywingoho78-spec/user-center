package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.common.Result;
import org.example.dto.LinkCreateReqDTO;
import org.example.dto.LinkCreateRespDTO;
import org.example.service.LinkService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/short-link/v1/link")
public class LinkController {

    private final LinkService linkService;

    @PostMapping
    public Result<LinkCreateRespDTO> create(@RequestBody @Valid LinkCreateReqDTO req) {
        return Result.success(linkService.createLink(req));
    }
}
