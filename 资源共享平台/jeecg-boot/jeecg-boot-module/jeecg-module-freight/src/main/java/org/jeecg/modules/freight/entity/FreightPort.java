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
@TableName("freight_port")
public class FreightPort implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "港口编码", width = 15)
    private String portCode;

    @Excel(name = "港口名称", width = 20)
    private String portName;

    @Excel(name = "英文名称", width = 20)
    private String portNameEn;

    @Excel(name = "国家", width = 15)
    private String country;

    @Excel(name = "地区", width = 15)
    private String region;

    @Excel(name = "港口类型", width = 15)
    private String portType;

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
