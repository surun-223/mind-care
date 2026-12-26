package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("confession")
public class Confession extends BaseEntity {
    private String anonymousNo;
    /** 真实作者 ID：仅服务端可见，VO 中不返回 */
    private Long authorId;
    private String nickname;
    private String content;
    /** JSON 数组，如 ["焦虑","失眠"] */
    private String moodTags;
    /** PENDING / REPLIED / HIDDEN */
    private String status;
    private Integer replyCount;
    /** NONE / HIGH：发布时按极端关键词识别 */
    private String riskLevel;
    /** 命中的风险关键词，逗号分隔 */
    private String riskHit;
    /** 是否已由老师介入处理 */
    private Integer riskHandled;
}
