package com.tianji.learning.controller;


import com.tianji.api.client.remark.RemarkClient;
import com.tianji.api.dto.remark.LikeRecordFormDTO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * <p>
 * 管理端点赞接口
 * </p>
 *
 * @author author
 * @since 2026-12-09
 */
@RestController
@RequestMapping("/likes")
@Api(tags = "管理端点赞接口")
@RequiredArgsConstructor
public class LikeAdminController {

    private final RemarkClient remarkClient;

    @ApiOperation("点赞/取消点赞（管理端）")
    @PostMapping
    public void like(@RequestBody @Valid LikeRecordFormDTO dto) {
        remarkClient.addLikeRecord(dto);
    }
}