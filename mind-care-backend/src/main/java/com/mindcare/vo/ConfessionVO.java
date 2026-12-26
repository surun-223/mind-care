package com.mindcare.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ConfessionVO {
    private Long id;
    private String anonymousNo;
    private String nickname;
    private String content;
    private String moodTags;
    private String status;
    private Integer replyCount;
    private LocalDateTime createTime;
    /** 当前登录用户是否为作者：仅用于前端显示删除按钮，不返回真实 authorId */
    private Boolean own;
    /** HIGH 时前端显示关怀提示 */
    private String riskLevel;
    /** 不返回 authorId，保护学生身份 */
    private List<ReplyVO> replies;

    @Data
    public static class ReplyVO {
        private Long id;
        private String content;
        private String counselorName;
        private Integer isAnonymous;
        private LocalDateTime createTime;
    }
}
