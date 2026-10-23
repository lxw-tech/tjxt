package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.api.cache.CategoryCache;
import com.tianji.api.client.course.CatalogueClient;
import com.tianji.api.client.course.CategoryClient;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.search.SearchClient;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.course.CataSimpleInfoDTO;
import com.tianji.api.dto.course.CatalogueDTO;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.course.CourseSimpleInfoDTO;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.dto.QuestionFormDTO;
import com.tianji.learning.domain.po.InteractionQuestion;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.query.QuestionAdminPageQuery;
import com.tianji.learning.domain.query.QuestionPageQuery;
import com.tianji.learning.domain.vo.QuestionAdminVO;
import com.tianji.learning.domain.vo.QuestionVO;
import com.tianji.learning.mapper.InteractionQuestionMapper;
import com.tianji.learning.service.IInteractionQuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.learning.service.IInteractionReplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 互动提问的问题表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-22
 */
@Service
@RequiredArgsConstructor
public class InteractionQuestionServiceImpl extends ServiceImpl<InteractionQuestionMapper, InteractionQuestion> implements IInteractionQuestionService {

    private final IInteractionReplyService replyService;
    private final UserClient userClient;
    private final SearchClient  searchClient;
    private final CourseClient courseClient;
    private final CatalogueClient  catalogueClient;
    private final CategoryCache  categoryCache;
    private final CategoryClient categoryClient;

    @Override
    public void saveQuestion(QuestionFormDTO questionDTO) {
        InteractionQuestion question = BeanUtils.copyProperties(questionDTO, InteractionQuestion.class);
        question.setUserId(UserContext.getUser());
        save(question);
    }

    @Override
    public PageDTO<QuestionVO> queryQuestionPage(QuestionPageQuery query) {
        //参数校验
        Long courseId = query.getCourseId();
        Long sectionId = query.getSectionId();
        if(courseId == null && sectionId == null){
            throw new BadRequestException("课程id和小节id不能都为空");
        }
        //分页查询:过滤条件+分页条件
        Page<InteractionQuestion> page = lambdaQuery()
                .select(InteractionQuestion.class,info -> !info.getProperty().equals("description"))
                .eq(query.getOnlyMine() != null, InteractionQuestion::getUserId, UserContext.getUser())
                .eq(courseId != null, InteractionQuestion::getCourseId, courseId)
                .eq(sectionId != null, InteractionQuestion::getSectionId, sectionId)
                .eq(InteractionQuestion::getHidden, false)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<InteractionQuestion> records = page.getRecords();
        if(CollectionUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        //根据id查询提问者和最近一次回答信息
        //noinspection MismatchedQueryAndUpdateOfCollection
        Set<Long> userIds = new HashSet<>();
        //noinspection MismatchedQueryAndUpdateOfCollection
        Set<Long> answerIds = new HashSet<>();
        //得到问题当中的提问者id和最近一次回答的id
        for (InteractionQuestion q : records) {
            if(!q.getAnonymity()){
                userIds.add(q.getUserId());
            }
            answerIds.add(q.getLatestAnswerId());
        }
        //根据id查询最近一次回答
        answerIds.remove(null);
        Map<Long, InteractionReply> replyMap = new HashMap<>(answerIds.size());
        if(CollectionUtils.isNotEmpty(answerIds)) {
            List<InteractionReply> replies = replyService.listByIds(answerIds);
            for (InteractionReply reply : replies) {
                replyMap.put(reply.getId(), reply);
                if(!reply.getAnonymity()) {
                    userIds.add(reply.getUserId());
                }
            }
        }
        //根据id查询用户信息(提问者)
        userIds.remove(null);
        Map<Long,UserDTO> userMap = new HashMap<>(userIds.size());
        if(CollectionUtils.isNotEmpty(userIds)) {
            List<UserDTO> users = userClient.queryUserByIds(userIds);
            userMap = users.stream()
                     .collect(Collectors.toMap(UserDTO::getId, user -> user));

        }
        //封装VO
        List<QuestionVO> voList = new ArrayList<>(records.size());
        for (InteractionQuestion r : records) {
            //将PO转换成VO
            QuestionVO vo = BeanUtils.copyProperties(r, QuestionVO.class);
            voList.add(vo);
            //封装提问者的信息
            if(!r.getAnonymity()) {
                UserDTO userDTO = userMap.get(r.getUserId());
                if (userDTO != null) {
                    vo.setUserName(userDTO.getUsername());
                    vo.setUserIcon(userDTO.getIcon());
                }
            }
            //封装最新一次回答的信息
            InteractionReply reply = replyMap.get(r.getLatestAnswerId());
            if(reply != null) {
                vo.setLatestReplyContent(reply.getContent());
                if(!reply.getAnonymity()) {
                    UserDTO user = userMap.get(reply.getUserId());
                    vo.setLatestReplyUser(user.getUsername());
                }
            }
        }
        return PageDTO.of(page, voList);
    }

    @Override
    public QuestionVO queryQuestionById(Long id) {
        //根据id查询数据
        InteractionQuestion question = getById(id);
        //数据校验
        if(question == null || question.getHidden()) {
            return null;
        }
        //查询提问者的信息
        UserDTO user = null;
        if(!question.getAnonymity()) {
            user = userClient.queryUserById(question.getUserId());
        }
        //封装VO
        QuestionVO vo = BeanUtils.copyProperties(question, QuestionVO.class);
        if(user != null) {
            vo.setUserName(user.getUsername());
            vo.setUserIcon(user.getIcon());
        }
        return vo;
    }

    @Override
    public PageDTO<QuestionAdminVO> queryQuestionPageAdmin(QuestionAdminPageQuery query) {
        //处理课程名称，得到课程id
        List<Long> cIds = null;
        if(StringUtils.isNotBlank(query.getCourseName())){
            cIds = searchClient.queryCoursesIdByName(query.getCourseName());
            if(CollectionUtils.isEmpty(cIds)){
                //课程名没有匹配到任何课程，直接返回空页
                return PageDTO.empty(0L,0L);
            }
        }
        //分页查询
        Integer status = query.getStatus();
        LocalDateTime begin = query.getBeginTime();
        LocalDateTime end = query.getEndTime();
        Page<InteractionQuestion> page = lambdaQuery()
                .in(cIds != null, InteractionQuestion::getCourseId, cIds)
                .eq(status != null, InteractionQuestion::getStatus, status)
                .gt(begin != null, InteractionQuestion::getCreateTime, begin)
                .lt(end != null, InteractionQuestion::getCreateTime, end)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<InteractionQuestion> records = page.getRecords();
        if(CollectionUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        //准备VO需要的数据：用户，课程，章节，分类
        Set<Long> userIds = new HashSet<>();
        Set<Long> courseIds = new HashSet<>();
        Set<Long> cataIds = new HashSet<>();
        //获取各种数据的Id集合
        for (InteractionQuestion q : records) {
            userIds.add(q.getUserId());
            courseIds.add(q.getCourseId());
            cataIds.add(q.getChapterId());
            cataIds.add(q.getSectionId());
        }
        //根据id查询用户
        List<UserDTO> users = userClient.queryUserByIds(userIds);
        Map<Long,UserDTO> userMap = new HashMap<>(userIds.size());
        if(CollectionUtils.isNotEmpty(users)){
            userMap = users.stream().collect(Collectors.toMap(UserDTO::getId, user -> user));
        }

        //根据id查询课程
        List<CourseSimpleInfoDTO> simpleInfoList = courseClient.getSimpleInfoList(courseIds);
        Map<Long,CourseSimpleInfoDTO> courseMap = new HashMap<>(simpleInfoList.size());
        if(CollectionUtils.isNotEmpty(simpleInfoList)){
            courseMap = simpleInfoList.stream().collect(Collectors.toMap(CourseSimpleInfoDTO::getId, c -> c));
        }

        //根据id查询章节
        List<CataSimpleInfoDTO> cataSimpleInfoDTOS = catalogueClient.batchQueryCatalogue(cataIds);
        Map<Long,CataSimpleInfoDTO> cataMap = new HashMap<>(cataIds.size());
        if(CollectionUtils.isNotEmpty(cataSimpleInfoDTOS)){
            cataMap = cataSimpleInfoDTOS.stream().collect(Collectors.toMap(CataSimpleInfoDTO::getId, c -> c));
        }

        //封装VO
        List<QuestionAdminVO> voList = new ArrayList<>(records.size());
        for (InteractionQuestion r : records) {
             //将PO转VO
            QuestionAdminVO vo = BeanUtils.copyProperties(r, QuestionAdminVO.class);
            voList.add(vo);
            //用户信息
            UserDTO userDTO = userMap.get(r.getUserId());
            if(userDTO != null){
                vo.setUserName(userDTO.getUsername());
            }
            //课程信息以及分类信息
            CourseSimpleInfoDTO courseSimpleInfoDTO = courseMap.get(r.getCourseId());
            if(courseSimpleInfoDTO != null){
                vo.setCourseName(courseSimpleInfoDTO.getName());
                vo.setCategoryName(categoryCache.getCategoryNames(courseSimpleInfoDTO.getCategoryIds()));
            }
            //章节信息
            CataSimpleInfoDTO chapter = cataMap.get(r.getChapterId());
            vo.setChapterName(chapter == null ? "" : chapter.getName());
            CataSimpleInfoDTO section = cataMap.get(r.getSectionId());
            vo.setSectionName(section == null ? "" : section.getName());
        }
        return PageDTO.of(page, voList);
    }

    @Override
    public QuestionAdminVO queryQuestionAdminById(Long id) {
        InteractionQuestion question = getById(id);
        QuestionAdminVO vo = BeanUtils.copyProperties(question, QuestionAdminVO.class);
        //查询用户信息
        UserDTO userDTO = userClient.queryUserById(question.getUserId());
        //查询课程信息
        CourseFullInfoDTO cInfo = courseClient.getCourseInfoById(question.getCourseId(), true, true);
        //封装VO
        vo.setStatus(1);
        vo.setUserName(userDTO.getUsername());
        vo.setUserIcon(userDTO.getIcon());
        vo.setCourseName(cInfo.getName());
        //设置教师名称
        List<Long> teacherIds = cInfo.getTeacherIds();
        List<UserDTO> teachers = userClient.queryUserByIds(teacherIds);
        String teacherName = "";
        for (UserDTO teacher : teachers) {
            teacherName += teacher.getUsername() + ",";
        }
        vo.setTeacherName(teacherName);
        //设置章,节,分类名称
        List<CataSimpleInfoDTO> chapter = catalogueClient.batchQueryCatalogue(Collections.singleton(question.getChapterId()));
        List<CataSimpleInfoDTO> section = catalogueClient.batchQueryCatalogue(Collections.singleton(question.getSectionId()));
        vo.setChapterName(chapter == null ? "" : chapter.get(0).getName());
        vo.setSectionName(section == null ? "" : section.get(0).getName());
        vo.setCategoryName(categoryCache.getCategoryNames(cInfo.getCategoryIds()));

        return vo;
    }

    @Override
    public void updateQuestion(Long id,QuestionFormDTO questionDTO) {
        Boolean anonymity = questionDTO.getAnonymity();
        String description = questionDTO.getDescription();
        String title = questionDTO.getTitle();
        lambdaUpdate()
                .set(anonymity != null ,InteractionQuestion::getAnonymity, anonymity)
                .set(title != null ,InteractionQuestion::getTitle, title)
                .set(StringUtils.isNotBlank(description),InteractionQuestion::getDescription, description)
                .eq(InteractionQuestion::getId, id)
                .update();
    }

    @Override
    public void deleteQuestion(Long id) {
        removeById(id);
    }

    @Override
    public void hiddenOrShowQuestion(Long id,boolean hidden) {
        lambdaUpdate().eq(InteractionQuestion::getId, id)
                .set(InteractionQuestion::getHidden, hidden)
                .update();
    }
}
