package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.common.Result;
import org.example.dto.GroupRespDTO;
import org.example.dto.GroupSaveReqDTO;
import org.example.dto.GroupSortReqDTO;
import org.example.dto.GroupUpdateReqDTO;
import org.example.service.GroupService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/short-link/v1/group")
public class GroupController {

    private final GroupService groupService;

    @PostMapping
    public Result<Void> save(@RequestBody @Valid GroupSaveReqDTO req) {
        groupService.saveGroup(req.getName());
        return Result.success();
    }

    @GetMapping
    public Result<List<GroupRespDTO>> list() {
        return Result.success(groupService.listGroup());
    }

    @PutMapping
    public Result<Void> update(@RequestBody @Valid GroupUpdateReqDTO req) {
        groupService.updateGroup(req);
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> delete(@RequestParam String gid) {
        groupService.deleteGroup(gid);
        return Result.success();
    }

    @PostMapping("/sort")
    public Result<Void> sort(@RequestBody List<GroupSortReqDTO> list) {
        groupService.sortGroup(list);
        return Result.success();
    }
}