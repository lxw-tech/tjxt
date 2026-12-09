package com.tianji.api.client.remark.fallback;

import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.tianji.api.client.learning.LearningClient;
import com.tianji.api.client.remark.RemarkClient;
import com.tianji.api.dto.leanring.LearningLessonDTO;
import com.tianji.api.dto.remark.LikeRecordFormDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

@Slf4j

public class RemarkClientFallback implements FallbackFactory<RemarkClient> {

    @Override
    public RemarkClient create(Throwable cause) {
        log.error("查询remark-service服务异常", cause);
        return new RemarkClient() {

            @Override
            public Set<Long> isBizLiked(String bizType, Collection<Long> bizIds) {
                return Collections.emptySet();
            }

            @Override
            public void addLikeRecord(LikeRecordFormDTO dto) {
            }

            @Override
            public Set<Long> queryLikedUserIds(Long bizId, String bizType) {
                return Collections.emptySet();
            }
        };
    }
}