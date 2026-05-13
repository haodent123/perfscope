package com.yisu.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("site_menu")
public class SiteMenu {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String label;
    private String link;
    private String target;
    private Integer sortOrder;
    private String icon;
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableField(exist = false)
    private List<SiteMenu> children;
}
