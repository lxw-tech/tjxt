package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.api.client.remark.RemarkClient;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.constants.RemarkConstants;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.dto.ReplyDTO;
import com.tianji.learning.domain.po.InteractionQuestion;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;
import com.tianji.learning.enums.QuestionStatus;
import com.tianji.learning.mapper.InteractionQuestionMapper;
import com.tianji.learning.mapper.InteractionReplyMapper;
import com.tianji.learning.service.IInteractionQuestionService;
import com.tianji.learning.service.IInteractionReplyService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 互动问题的回答或评论 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-22
 */
@Service
@RequiredArgsConstructor
public class InteractionReplyServiceImpl extends ServiceImpl<InteractionReplyMapper, InteractionReply> implements IInteractionReplyService {

    private final InteractionQuestionMapper questionMapper;
    private final UserClient userClient;
    private final RemarkClient remarkClient;

    @Override
    @Transactional
    public void addReply(ReplyDTO replyDTO) {
        //1.保存回答或评论
        Long questionId = replyDTO.getQuestionId();
        InteractionReply reply = BeanUtils.copyBean(replyDTO, InteractionReply.class);
        reply.setUserId(UserContext.getUser());
        save(reply);

        Long answerId = replyDTO.getAnswerId();
        if(answerId == null){
            //2.1.回答：记录问题的最近一次回答id
            questionMapper.update(null, Wrappers.lambdaUpdate(InteractionQuestion.class)
                    .set(InteractionQuestion::getLatestAnswerId,reply.getId())
                    .eq(InteractionQuestion::getId,questionId));
            //2.2.学生回答：问题的回答次数加1（评论不算回答）
            if(Boolean.TRUE.equals(replyDTO.getIsStudent())){
                questionMapper.update(null,Wrappers.lambdaUpdate(InteractionQuestion.class)
                        .setSql("answer_times = answer_times + 1")
                        .eq(InteractionQuestion::getId,questionId));
            }
        }else{
            //2.3.评论：上级回答的评论次数加1
            lambdaUpdate()
                    .setSql("reply_times = reply_times + 1")
                    .eq(InteractionReply::getId,answerId)
                    .update();
        }

        //3.问题置为未查看，等待管理端处理
        questionMapper.update(null,Wrappers.lambdaUpdate(InteractionQuestion.class)
                .set(InteractionQuestion::getStatus, QuestionStatus.UN_CHECK)
                .eq(InteractionQuestion::getId,questionId));
    }

    @Override
    public PageDTO<ReplyVO> pageQuery(ReplyPageQuery replyPageQuery) {
        //参数校验
        Long questionId = replyPageQuery.getQuestionId();
        Long answerId = replyPageQuery.getAnswerId();
        if(questionId == null &&  answerId == null){
            throw new BadRequestException("问题id和回答id不能都为空");
        }
        if(answerId != null && answerId <= 0){
            throw new BadRequestException("回答id不合法");
        }
        //分页查询：过滤条件+分页条件
        Page<InteractionReply> page = lambdaQuery()
                .eq(InteractionReply::getHidden,false)
                .eq(questionId != null ,InteractionReply::getQuestionId,questionId)
                .eq(answerId != null,InteractionReply::getAnswerId,answerId)
                .eq(answerId == null ,InteractionReply::getAnswerId,0)
                .page(replyPageQuery.toMpPageDefaultSortByCreateTimeDesc());
        List<InteractionReply> records = page.getRecords();
        if(CollectionUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }

        //根据id查询回答者id,回复的目标用户id
        Set<Long> userIds = new HashSet<>();
        Set<Long> targetUserIds = new HashSet<>();

        for (InteractionReply r : records) {
            if(!r.getAnonymity()) {
                userIds.add(r.getUserId());
            }
            targetUserIds.add(r.getTargetUserId());
        }
        //根据id查询回答者信息
        userIds.remove(null);
        Map<Long, UserDTO> userMap = new HashMap<>(userIds.size());
        if(CollectionUtils.isNotEmpty(userIds)){
            List<UserDTO> users = userClient.queryUserByIds(userIds);
            if(CollectionUtils.isNotEmpty(users)){
                userMap = users.stream()
                        .collect(Collectors.toMap(UserDTO::getId, user -> user));
            }

        }
        //查询被评论的用户昵称
        targetUserIds.remove(null);
        Map<Long, UserDTO> targetUserMap = new HashMap<>(targetUserIds.size());
        if(CollectionUtils.isNotEmpty(targetUserIds)){
            List<UserDTO> targetUsers = userClient.queryUserByIds(targetUserIds);
            if(CollectionUtils.isNotEmpty(targetUsers)){
                targetUserMap = targetUsers.stream()
                        .collect(Collectors.toMap(UserDTO::getId, user -> user));
            }
        }

        //查询当前用户对这些回答的点赞状态
        Set<Long> likedIds = remarkClient.isBizLiked(
                RemarkConstants.BIZ_TYPE_QA,
                records.stream().map(InteractionReply::getId).collect(Collectors.toList()));

        //封装VO
        List<ReplyVO> voList = new ArrayList<>(records.size());
        for (InteractionReply r : records) {
            //将PO转换成VO
            ReplyVO vo = BeanUtils.copyProperties(r, ReplyVO.class);
            vo.setUserId(null);
            //封装当前用户的点赞状态
            vo.setLiked(likedIds != null && likedIds.contains(r.getId()));
            voList.add(vo);
            //封装回答者信息
            if(!r.getAnonymity()) {
                UserDTO userDTO = userMap.get(r.getUserId());
                if(userDTO != null){
                    vo.setUserId(userDTO.getId());
                    vo.setUserIcon(userDTO.getIcon());
                    vo.setUserName(userDTO.getName());
                    vo.setUserType(userDTO.getType());
                }
            }
            UserDTO targetUser = targetUserMap.get(r.getTargetUserId());
            if(targetUser != null){
                vo.setTargetUserName(targetUser.getName());
            }
        }
        return PageDTO.of(page,voList);
    }

    @Override
    public PageDTO<ReplyVO> pageQueryAdmin(ReplyPageQuery replyPageQuery) {
        Long questionId = replyPageQuery.getQuestionId();
        Long answerId = replyPageQuery.getAnswerId();
        if (questionId == null && answerId == null) {
            throw new BadRequestException("问题id和回答id不能都为空");
        }
        Long userId = UserContext.getUser();

        Page<InteractionReply> page = lambdaQuery()
                .eq(answerId == null, InteractionReply::getQuestionId, questionId)
                .eq(answerId == null, InteractionReply::getAnswerId, 0)
                .eq(answerId != null, InteractionReply::getAnswerId, answerId)
                .page(replyPageQuery.toMpPageDefaultSortByCreateTimeDesc());

        List<InteractionReply> records = page.getRecords();
        if (CollectionUtils.isEmpty(records)) {
            return PageDTO.empty(page);
        }

        Set<Long> userIds = records.stream().map(InteractionReply::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> targetUserIds = records.stream().map(InteractionReply::getTargetUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, UserDTO> userMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(userIds)) {
            List<UserDTO> users = userClient.queryUserByIds(userIds);
            if (CollectionUtils.isNotEmpty(users)) {
                userMap = users.stream().collect(Collectors.toMap(UserDTO::getId, u -> u));
            }
        }
        Map<Long, UserDTO> targetUserMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(targetUserIds)) {
            List<UserDTO> targets = userClient.queryUserByIds(targetUserIds);
            if (CollectionUtils.isNotEmpty(targets)) {
                targetUserMap = targets.stream().collect(Collectors.toMap(UserDTO::getId, u -> u));
            }
        }

        Set<Long> likedIds = remarkClient.isBizLiked(RemarkConstants.BIZ_TYPE_QA,
                records.stream().map(InteractionReply::getId).collect(Collectors.toList()));

        List<ReplyVO> voList = new ArrayList<>(records.size());
        for (InteractionReply r : records) {
            ReplyVO vo = BeanUtils.copyProperties(r, ReplyVO.class);
            UserDTO user = userMap.get(r.getUserId());
            if (user != null) {
                vo.setUserName(user.getName());
                vo.setUserIcon(user.getIcon());
                vo.setUserType(user.getType());
            }
            vo.setLiked(CollectionUtils.isNotEmpty(likedIds) && likedIds.contains(r.getId()));
            UserDTO target = targetUserMap.get(r.getTargetUserId());
            if (target != null) {
                vo.setTargetUserName(target.getName());
            }
            voList.add(vo);
        }
        return PageDTO.of(page, voList);
    }

    @Override
    public ReplyVO queryReplyAdminById(Long id) {
        Long userId = UserContext.getUser();
        InteractionReply reply = getById(id);
        if(reply == null ){
            throw new BadRequestException("回复不存在");
        }

        ReplyVO vo = BeanUtils.copyProperties(reply, ReplyVO.class);
        UserDTO userDTO = userClient.queryUserById(reply.getUserId());
        if(userDTO != null){
            vo.setUserName(userDTO.getName());
            vo.setUserIcon(userDTO.getIcon());
            vo.setUserType(userDTO.getType());
        }
        Set<Long> userIds = remarkClient.isBizLiked(RemarkConstants.BIZ_TYPE_QA, Collections.singleton(id));
        if(CollectionUtils.isNotEmpty(userIds) && userIds.contains(userId)){
            vo.setLiked(true);
        }else{
            vo.setLiked(false);
        }
        if(reply.getTargetUserId() != null){
            UserDTO targetUser = userClient.queryUserById(reply.getTargetUserId());
            if(targetUser != null){
                vo.setTargetUserName(targetUser.getName());
            }
        }
        return vo;
    }

    @Override
    public void hiddenOrShow(Long id, Boolean hidden) {
        InteractionReply reply = getById(id);
        if(reply == null ){
            throw new BadRequestException("回复不存在");
        }
        lambdaUpdate()
                .eq(InteractionReply::getId, id)
                .set(InteractionReply::getHidden, hidden)
                .update();
    }
}