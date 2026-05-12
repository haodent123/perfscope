package org.jeecg.modules.freight.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
@TableName("freight_index_route_mapping")
public class FreightIndexRouteMapping implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "指数名称", width = 15)
    private String indexName;

    @Excel(name = "指数航线代码", width = 15)
    private String indexRouteCode;

    @Excel(name = "指数航线名称", width = 20)
    private String indexRouteName;

    @Excel(name = "系统航线代码", width = 15)
    private String systemRouteCode;

    @Excel(name = "启运港", width = 15)
    private String portFrom;

    @Excel(name = "目的港", width = 15)
    private String portTo;

    @Excel(name = "启运区域", width = 15)
    private String areaFrom;

    @Excel(name = "目的区域", width = 15)
    private String areaTo;

    @Excel(name = "单位", width = 10)
    private String unit;

    @Excel(name = "权重%", width = 10)
    private BigDecimal weightPct;

    @Excel(name = "备注", width = 30)
    private String remark;

    @Excel(name = "创建人", width = 15)
    private String createBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Excel(name = "更新人", width = 15)
    private String updateBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @Excel(name = "所属部门", width = 15)
    private String sysOrgCode;

    @Excel(name = "所属公司", width = 15)
    private String sysCompanyCode;
}
