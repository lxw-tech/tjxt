package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.DateUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.constant.RedisConstants;
import com.tianji.learning.domain.po.PointsBoard;
import com.tianji.learning.domain.query.PointsBoardQuery;
import com.tianji.learning.domain.vo.PointsBoardItemVO;
import com.tianji.learning.domain.vo.PointsBoardVO;
import com.tianji.learning.mapper.PointsBoardMapper;
import com.tianji.learning.service.IPointsBoardService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.BoundZSetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 学霸天梯榜 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@Service
@RequiredArgsConstructor
public class PointsBoardServiceImpl extends ServiceImpl<PointsBoardMapper, PointsBoard> implements IPointsBoardService {

    private final UserClient userClient;
    private final PointsBoardMapper pointsBoardMapper;
    private final StringRedisTemplate redisTemplate;
    @Override
    public void createPointsBoardTableBySeason(Integer season) {
        getBaseMapper().createPointsBoardTable("points_board" + season);
    }

    @Override
    public PointsBoardVO queryPointsBoardBySeason(PointsBoardQuery query) {
        //判断是否是查询当前赛季
        Long season = query.getSeason();
        boolean isCurrent = season == null || season == 0;
        //获取Redis的Key
        LocalDateTime now = LocalDateTime.now();
        String key = RedisConstants.POINTS_RECORD_KEY_PREFIX + now.format(DateUtils.POINTS_BOARD_SUFFIX_FORMATTER);
        //查询我的积分和排名
        PointsBoard myBoard = isCurrent ?
                queryMyCurrentBoard(key) :
                queryMyHistoryBoard(season);
        //查询榜单列表
        List<PointsBoard> list= isCurrent ?
                queryCurrentBoardList(key,query.getPageNo(),query.getPageSize()) :
                queryHitstoryBoardList(query);
        //封装VO
        PointsBoardVO vo = new PointsBoardVO();
        if(myBoard != null){
            vo.setPoints(myBoard.getPoints());
            vo.setRank(myBoard.getRank());
        }
        //noinspection MismatchedQueryAndUpdateOfCollection
        //PO转VO
        if(CollUtils.isEmpty(list)){
            return vo;
        }

        //查询用户信息
        Set<Long> uIds = list.stream().map(PointsBoard::getUserId).collect(Collectors.toSet());
        List<UserDTO> users = userClient.queryUserByIds(uIds);
        Map<Long, String> userMap = new HashMap<>(uIds.size());
        if(CollUtils.isNotEmpty(users)){
            userMap = users.stream().collect(Collectors.toMap(UserDTO::getId, UserDTO::getName));
        }
        //处理榜单列表
        List<PointsBoardItemVO> items = new ArrayList<>(list.size());
        for (PointsBoard p : list) {
            PointsBoardItemVO voItem = new PointsBoardItemVO();
            items.add(voItem);
            voItem.setPoints(p.getPoints());
            voItem.setRank(p.getRank());
            voItem.setName(userMap.get(p.getUserId()));
        }
        vo.setBoardList(items);
        return vo;
    }

    private List<PointsBoard> queryHitstoryBoardList(PointsBoardQuery query) {
        // 分页查询历史赛季榜单，按名次升序
        Page<PointsBoard> page = pointsBoardMapper.selectPage(
                new Page<>(query.getPageNo(), query.getPageSize()),
                new QueryWrapper<PointsBoard>().lambda()
                        .eq(PointsBoard::getSeason, query.getSeason())
                        .orderByAsc(PointsBoard::getRank));
        return page.getRecords();
    }

    @Override
    public List<PointsBoard> queryCurrentBoardList(String key, Integer pageNo, Integer pageSize) {
        int from = (pageNo - 1) * pageSize;
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(key, from, from + pageSize - 1);
        if(CollUtils.isEmpty(tuples)){
            return CollUtils.emptyList();
        }
        //封装
        int rank = from + 1;
        List<PointsBoard> list = new ArrayList<>(tuples.size());
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String userId = tuple.getValue();
            Double points = tuple.getScore();
            if(userId == null || points == null){
                continue;
            }
            PointsBoard p = new PointsBoard();
            p.setUserId(Long.valueOf(userId));
            p.setPoints(points.intValue());
            p.setRank(rank++);
            list.add(p);
        }
        return list;
    }

    private PointsBoard queryMyHistoryBoard(Long season) {
        // 获取当前登录用户
        Long userId = UserContext.getUser();
        // 按赛季和用户查询历史榜单，取最新一条
        return pointsBoardMapper.selectList(
                        new QueryWrapper<PointsBoard>().lambda()
                                .eq(PointsBoard::getSeason, season)
                                .eq(PointsBoard::getUserId, userId)
                                .orderByDesc(PointsBoard::getRank))
                .stream().findFirst().orElse(null);
    }

    private PointsBoard queryMyCurrentBoard(String key) {
        String userId = UserContext.getUser().toString();
        //绑定key
        BoundZSetOperations<String, String> ops = redisTemplate.boundZSetOps(key);
        //查询积分
        Double points = ops.score(userId);
        //查询排名
        Long rank = ops.reverseRank(userId);
        //封装返回
        PointsBoard board = new PointsBoard();
        board.setPoints(points == null ? 0 : points.intValue());
        board.setRank(rank == null ? 0 : rank.intValue() + 1);
        return board;
    }


}
