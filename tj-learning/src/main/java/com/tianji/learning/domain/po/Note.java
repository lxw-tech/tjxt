package com.tianji.learning.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户端笔记表
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("note")
public class Note implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 笔记id（雪花算法生成）
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属课程id
     */
    private Long courseId;

    /**
     * 所属章id
     */
    private Long chapterId;

    /**
     * 所属小节id
     */
    private Long sectionId;

    /**
     * 笔记作者（用户id）
     */
    private Long authorId;

    /**
     * 笔记内容，前端限制500字
     */
    private String content;

    /**
     * 是否私密笔记：0-否，1-是
     */
    private Boolean isPrivate;

    /**
     * 笔记对应的视频秒数（前端 currentTime）
     */
    private Integer noteMoment;

    /**
     * 被引用（采集）次数
     */
    private Integer usedTimes;

    /**
     * 点赞次数，由 remark 服务 MQ 回写
     */
    private Integer likedTimes;

    /**
     * 是否被隐藏：0-显示，1-隐藏
     */
    private Boolean hidden;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;


}
