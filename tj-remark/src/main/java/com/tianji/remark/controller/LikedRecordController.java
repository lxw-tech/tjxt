package com.tianji.remark.controller;


import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.service.ILikedRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.List;

/**
 * <p>
 * 点赞记录表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@RestController
@RequestMapping("/likes")
@RequiredArgsConstructor
@Api(tags = "点赞接口开发")
public class LikedRecordController {
    private final ILikedRecordService likedRecordService;

    @ApiOperation("点赞或取消点赞")
    @PostMapping
    public void addLikeRecord(@RequestBody LikeRecordFormDTO  likeRecordFormDTO) {
        likedRecordService.addLikeRecord(likeRecordFormDTO);
    }

    @GetMapping("list")
    @ApiOperation("查询指定业务Id的点赞状态")
    public Set<Long> isBizLiked(@RequestParam("bizType") String bizType,
                                @RequestParam("bizIds") List<Long> bizIds) {
        return likedRecordService.isBizLiked(bizType, bizIds);
    }

}