package com.tianji.user.controller;

import com.tianji.user.service.ICodeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 验证码相关接口
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@RestController
@RequestMapping("/code")
@Api(tags = "验证码相关接口")
@RequiredArgsConstructor
public class CodeController {

    private final ICodeService codeService;

    @ApiOperation("发送手机验证码")
    @PostMapping("/verifycode")
    public void sendVerifyCode(@RequestParam("cellPhone") String cellPhone) {
        codeService.sendVerifyCode(cellPhone);
    }
}