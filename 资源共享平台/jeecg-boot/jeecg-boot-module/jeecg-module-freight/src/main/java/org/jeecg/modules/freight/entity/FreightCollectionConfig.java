package org.jeecg.modules.freight.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("freight_collection_config")
public class FreightCollectionConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "指标名称", width = 20)
    private String indexName;

    @Excel(name = "来源地址", width = 30)
    private String sourceUrl;

    @Excel(name = "采集类型", width = 15)
    private String collectType;

    @Excel(name = "Cron表达式", width = 20)
    private String cronExpr;

    @Excel(name = "是否启用", width = 10)
    private Integer enabled;

    @Excel(name = "上次采集时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastCollectTime;

    @Excel(name = "上次采集状态", width = 15)
    private String lastCollectStatus;

    @Excel(name = "配置JSON", width = 30)
    private String configJson;

    @Excel(name = "备注", width = 30)
    private String remark;

    @Excel(name = "创建人", width = 15)
    private String createBy;

    @Excel(name = "创建时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Excel(name = "更新人", width = 15)
    private String updateBy;

    @Excel(name = "更新时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @Excel(name = "所属部门", width = 15)
    private String sysOrgCode;

    @Excel(name = "所属公司", width = 15)
    private String sysCompanyCode;
}
