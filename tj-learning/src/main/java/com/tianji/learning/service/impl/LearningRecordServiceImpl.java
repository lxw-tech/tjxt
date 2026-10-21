package com.tianji.learning.service.impl;

import com.tianji.api.client.course.CourseClient;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.leanring.LearningLessonDTO;
import com.tianji.api.dto.leanring.LearningRecordDTO;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.exceptions.DbException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.dto.LearningRecordFormDTO;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.po.LearningRecord;
import com.tianji.learning.enums.LessonStatus;
import com.tianji.learning.enums.SectionType;
import com.tianji.learning.mapper.LearningRecordMapper;
import com.tianji.learning.service.ILearningLessonService;
import com.tianji.learning.service.ILearningRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.learning.utils.LearningRecordDelayTaskHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 学习记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-20
 */
@Service
@RequiredArgsConstructor
public class LearningRecordServiceImpl extends ServiceImpl<LearningRecordMapper, LearningRecord> implements ILearningRecordService {
    
    private final ILearningLessonService lessonService;
    private final CourseClient  courseClient;
    private final LearningRecordDelayTaskHandler taskHandler;
    @Override
    public LearningLessonDTO queryLearningRecordByCourse(Long courseId) {
        Long userId = UserContext.getUser();
        LearningLesson lesson = lessonService.queryByUserAndCourseId(userId, courseId);
        if (lesson == null) {
            // 用户没有报名该课程（免费试看场景），由调用方决定如何处理
            return null;
        }
        @SuppressWarnings("unchecked") List<LearningRecord> records = lambdaQuery()
                .eq(LearningRecord::getLessonId, lesson.getId())
                .orderByDesc(LearningRecord::getUpdateTime)
                .list();
        LearningLessonDTO dto = new LearningLessonDTO();
        dto.setId(lesson.getId());
        dto.setLatestSectionId(lesson.getLatestSectionId());
        dto.setRecords(BeanUtils.copyToList(records, LearningRecordDTO.class));
        return dto;
    }

    @Override
    public void addLearningRecord(LearningRecordFormDTO recordFormDTO) {
        Long userId = UserContext.getUser();
        //处理学习记录
        boolean finished = false;
        if(recordFormDTO.getSectionType() == SectionType.VIDEO) {
            //处理视频
            finished = handleVideoRecord(userId,recordFormDTO);
        }else{
            //处理考试
            finished = handleExamRecord(userId,recordFormDTO);
        }
        if(!finished){
            //没有新学完的小节，无需更新课表中的学习记录
            return;
        }
        //处理课表数据
        handleLearningLessonsChanges(recordFormDTO);
    }


    private void handleLearningLessonsChanges(LearningRecordFormDTO recordFormDTO) {
        //查询课表
        LearningLesson lesson = lessonService.getById(recordFormDTO.getLessonId());
        if(lesson == null) {
            throw new BizIllegalException("课程不存在，无法更新数据");
        }
        boolean allLearned = false;
        //判断是否有新的完成小节

            //如果有新的完成的小节，则需要查询课程数据
            CourseFullInfoDTO cInfo = courseClient.getCourseInfoById(lesson.getCourseId(), false, false);
            if(cInfo == null) {
                throw new BizIllegalException("课程不存在，无法更新数据");
            }
            //比较课程是否全部学完：已学习小节 >= 课程总小节
            allLearned = lesson.getLearnedSections() + 1 >=  cInfo.getSectionNum();

        //更新课表
        lessonService.lambdaUpdate()
                .set(lesson.getLearnedSections() == 0, LearningLesson::getStatus, LessonStatus.LEARNING.getValue())
                .set(allLearned,LearningLesson::getStatus,LessonStatus.FINISHED.getValue())
                .setSql("learned_sections = learned_sections + 1")
                .eq(LearningLesson::getId,lesson.getId())
                .update();
    }

    private boolean handleVideoRecord(Long userId, LearningRecordFormDTO recordFormDTO) {
        //查询旧的学习记录
        LearningRecord old = queryOldRecord(recordFormDTO.getLessonId(),recordFormDTO.getSectionId());
        //判断是否存在
        if(old == null) {
            //不存在，则新增
            //转换PO
            LearningRecord record = BeanUtils.copyBean(recordFormDTO, LearningRecord.class);
            record.setUserId(userId);
            boolean success;
            try {
                success = save(record);
            } catch (DuplicateKeyException e) {
                // 并发提交时另一个请求已经插入同一小节记录，忽略本次，下一次心跳会走更新逻辑
                return false;
            }
            if(!success) {
                throw new DbException("新增学习记录失败");
            }
            return false;
        }
        //存在，则更新
        //判断是否是第一次完成
        boolean finished = !old.getFinished() && recordFormDTO.getMoment() * 2 >= recordFormDTO.getDuration();
        if(!finished){
            LearningRecord record = new LearningRecord();
            record.setLessonId(recordFormDTO.getLessonId());
            record.setSectionId(recordFormDTO.getSectionId());
            record.setMoment(recordFormDTO.getMoment());
            record.setId(old.getId());
            record.setFinished(old.getFinished() );
            taskHandler.addLearningRecordTask(record);
            return false;
        }
        //更新数据
        boolean success  = lambdaUpdate()
                .set(LearningRecord::getMoment,recordFormDTO.getMoment())
                .set(finished,LearningRecord::getFinished,true)
                .set(finished,LearningRecord::getFinishTime,recordFormDTO.getCommitTime())
                .eq(LearningRecord::getId,old.getId())
                .update();
        if(!success) {
            throw new DbException("更新学习记录失败");
        }
        //清理缓存
        taskHandler.cleanRecordCache(recordFormDTO.getLessonId(), recordFormDTO.getSectionId());
        return true;
    }

    private LearningRecord  queryOldRecord(Long lessonId,Long sectionId) {
        //查询缓存
        LearningRecord record = taskHandler.readRecordCache(lessonId, sectionId);
        if(record != null) {
            return record;
        }
        // 加上 limit 1：即使历史数据里存在重复记录，也不会抛 TooManyResultsException
         record = lambdaQuery()
                .eq(LearningRecord::getLessonId, lessonId)
                .eq(LearningRecord::getSectionId, sectionId)
                .orderByAsc(LearningRecord::getId)
                .last("limit 1")
                .one();
         taskHandler.writeRecordCache(record);
         return record;
    }

    private boolean handleExamRecord(Long userId,LearningRecordFormDTO recordFormDTO){
        //转换DTO为PO
        LearningRecord record = BeanUtils.copyBean(recordFormDTO, LearningRecord.class);
        //填充数据
        record.setUserId(userId);
        record.setFinished(true);
        record.setFinishTime(recordFormDTO.getCommitTime());
        //写入数据库
        boolean success = save(record);
        if(!success) {
            throw new DbException("新增考试记录失败!");
        }
        return true;
    }
}
