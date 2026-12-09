package com.tianji.api.client.remark;

import com.tianji.api.client.remark.fallback.RemarkClientFallback;
import com.tianji.api.dto.remark.LikeRecordFormDTO;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.Set;

@FeignClient(value = "remark-service",fallbackFactory =  RemarkClientFallback.class)
public interface RemarkClient {

    @GetMapping("/likes/list")
    Set<Long> isBizLiked(@RequestParam("bizType") String bizType,
                         @RequestParam("bizIds") Collection<Long> bizIds);

    @PostMapping("likes")
    void addLikeRecord(@RequestBody LikeRecordFormDTO dto);

}