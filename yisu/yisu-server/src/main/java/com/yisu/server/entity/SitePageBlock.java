package com.yisu.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("site_page_block")
public class SitePageBlock {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String pageKey;
    private String blockKey;
    private String tabKey;
    private String title;
    private String description;
    private String contentJson;
    private Integer visible;
    private Integer sortOrder;
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
