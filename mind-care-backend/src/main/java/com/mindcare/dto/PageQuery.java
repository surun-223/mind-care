package com.mindcare.dto;

import lombok.Data;

@Data
public class PageQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String status;
    /** 咨询师认证状态筛选：0未认证 1待审核 2已认证 */
    private Integer certification;
}
