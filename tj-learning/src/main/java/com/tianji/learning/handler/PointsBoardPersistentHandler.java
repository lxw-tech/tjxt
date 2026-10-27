package com.tianji.learning.handler;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.tianji.common.utils.DateUtils;
import com.tianji.learning.constant.RedisConstants;
import com.tianji.learning.domain.po.PointsBoard;
import com.tianji.learning.service.IPointsBoardSeasonService;
import com.tianji.learning.service.IPointsBoardService;
import com.tianji.learning.utils.TableInfoContext;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PointsBoardPersistentHandler {

    private final IPointsBoardSeasonService seasonService;

    private final IPointsBoardService pointsBoardService;
    private final IPointsBoardService boardService;
    private final StringRedisTemplate redisTemplate;

    @XxlJob("createTableJob")
    public void createPointsBoardTable() {
        //LocalDateTime time = LocalDateTime.now().minusMonths(1);
        LocalDateTime time = LocalDateTime.now();
        Integer season = seasonService.querySeasonByTime(time);
        if(season==null){
            return;
        }
        boardService.createPointsBoardTableBySeason(season);
    }

    @XxlJob("savePointsBoard2DB")
    public void savePointsBoard2DB() {
        //LocalDateTime time = LocalDateTime.now().minusMonths(1);
        LocalDateTime time = LocalDateTime.now();
        //动态计算表名
        Integer season = seasonService.querySeasonByTime(time);
        TableInfoContext.setInfo("points_board" + season);
        //查询榜单数据
        //拼接Key
        String key = RedisConstants.POINTS_RECORD_KEY_PREFIX + time.format(DateUtils.POINTS_BOARD_SUFFIX_FORMATTER);
        //查询数据
        int index = XxlJobHelper.getShardIndex();
        int total = XxlJobHelper.getShardTotal();
        int pageNo = index + 1;
        int pageSize = 1000;
        while(true){
            List<PointsBoard> boardList = pointsBoardService.queryCurrentBoardList(key, pageNo, pageSize);
            if(CollectionUtils.isEmpty(boardList)){
                break;
            }
            boardList.forEach(b -> {
                b.setId(b.getRank().longValue());
                b.setRank(null);
            });
            //持久化
            pointsBoardService.saveBatch(boardList);
            pageNo += total;
        }
        TableInfoContext.remove();
    }

    @XxlJob("clearPointsBoardFromRedis")
    public void clearPointBoardFromRedis() {
        //LocalDateTime time = LocalDateTime.now().minusMonths(1);
        LocalDateTime time = LocalDateTime.now();
        //拼接Key
        String key = RedisConstants.POINTS_RECORD_KEY_PREFIX + time.format(DateUtils.POINTS_BOARD_SUFFIX_FORMATTER);
        redisTemplate.unlink(key);
    }

}
