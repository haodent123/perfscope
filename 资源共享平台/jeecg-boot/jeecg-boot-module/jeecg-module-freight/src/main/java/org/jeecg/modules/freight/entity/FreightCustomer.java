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
@TableName("freight_customer")
public class FreightCustomer implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "客户编码", width = 15)
    private String customerCode;

    @Excel(name = "客户名称", width = 20)
    private String customerName;

    @Excel(name = "客户类型", width = 15)
    private String customerType;

    @Excel(name = "联系人", width = 15)
    private String contactPerson;

    @Excel(name = "电话", width = 15)
    private String phone;

    @Excel(name = "邮箱", width = 20)
    private String email;

    @Excel(name = "所属行业", width = 15)
    private String industry;

    @Excel(name = "客户来源", width = 15)
    private String source;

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
