package com.mindcare.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "业务冲突，请刷新后重试"),
    SERVER_ERROR(500, "服务器内部错误"),

    USER_NOT_EXIST(10001, "用户不存在"),
    PASSWORD_ERROR(10002, "账号或密码错误"),
    USER_DISABLED(10003, "账号已被禁用"),
    CODE_EXPIRED(10004, "验证码已过期"),

    SCHEDULE_NOT_FREE(20001, "该时段已被预约，请选择其他时段"),
    SCHEDULE_EXPIRED(20002, "预约时段已过，不可再预约"),
    APPOINTMENT_STATE_INVALID(20004, "预约状态不允许该操作"),
    NO_PERMISSION_OPERATE(20003, "只能操作自己的预约"),

    SCALE_NOT_FOUND(30001, "量表不存在或已停用"),
    QUESTION_INCOMPLETE(30002, "作答不完整，请完成全部题目"),
    ANSWER_SCORE_INVALID(30003, "答案分值不合法"),

    ARTICLE_NOT_FOUND(40001, "资讯不存在或已下架"),
    CONFESSION_NOT_FOUND(50001, "倾诉内容不存在"),
    FILE_TYPE_NOT_ALLOWED(60001, "不支持的文件类型"),
    FILE_TOO_LARGE(60002, "文件大小超出限制");

    private final int code;
    private final String message;
}
