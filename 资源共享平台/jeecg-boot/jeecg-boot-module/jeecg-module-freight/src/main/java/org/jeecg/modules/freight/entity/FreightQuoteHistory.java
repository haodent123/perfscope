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
@TableName("freight_quote_history")
public class FreightQuoteHistory implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "客户ID", width = 15)
    private String customerId;

    @Excel(name = "客户名称", width = 20)
    private String customerName;

    @Excel(name = "航线编码", width = 15)
    private String routeCode;

    @Excel(name = "起运港", width = 15)
    private String portFrom;

    @Excel(name = "目的港", width = 15)
    private String portTo;

    @Excel(name = "运输方式", width = 15)
    private String transportType;

    @Excel(name = "有效期开始", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date periodStart;

    @Excel(name = "有效期结束", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date periodEnd;

    @Excel(name = "成本价", width = 15)
    private BigDecimal costPrice;

    @Excel(name = "报价", width = 15)
    private BigDecimal quotePrice;

    @Excel(name = "中标结果", width = 15)
    private Integer bidResult;

    @Excel(name = "投标日期", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date bidDate;

    @Excel(name = "货量", width = 15)
    private BigDecimal volume;

    @Excel(name = "货物类型", width = 15)
    private String cargoType;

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
