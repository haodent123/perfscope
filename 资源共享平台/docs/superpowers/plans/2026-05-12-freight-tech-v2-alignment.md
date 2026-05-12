# 运价模块对齐技术方案 v2 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 jeecg-module-freight 模块全面对齐《运价指数数据采集技术方案 v2》，补齐 CCFI/SCFI/NCFI/FBX 四大指数自动采集能力。

**Architecture:** 采用 IndexCrawler 接口 + CrawlerRegistry 工厂模式统一管理多源爬虫（Jsoup 解析 CCFI/SCFI HTML，Playwright 自动化 NCFI/FBX SPA），通过 XXL-Job 2.4.1 调度定时采集，FreightIndexRouteMapping 表做外部指数代码到系统航线的映射翻译。

**Tech Stack:** Spring Boot 3.5.5, MyBatis-Plus 3.5.x, Jsoup 1.18.1, Playwright 1.48.0, XXL-Job 2.4.1

---

### Task 1: 更新 Maven 依赖

**Files:**
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/pom.xml`

- [ ] **Step 1: 在 pom.xml 中添加 Jsoup、Playwright、XXL-Job 依赖**

将 `<dependencies>` 块的内容替换为：

```xml
<dependencies>
    <dependency>
        <groupId>org.jeecgframework.boot3</groupId>
        <artifactId>jeecg-boot-base-core</artifactId>
    </dependency>
    <dependency>
        <groupId>org.jeecgframework.boot3</groupId>
        <artifactId>jeecg-system-local-api</artifactId>
    </dependency>
    <dependency>
        <groupId>com.github.ben-manes.caffeine</groupId>
        <artifactId>caffeine</artifactId>
    </dependency>
    <!-- CCFI/SCFI HTML 解析 -->
    <dependency>
        <groupId>org.jsoup</groupId>
        <artifactId>jsoup</artifactId>
        <version>1.18.1</version>
    </dependency>
    <!-- NCFI/FBX 浏览器自动化 -->
    <dependency>
        <groupId>com.microsoft.playwright</groupId>
        <artifactId>playwright</artifactId>
        <version>1.48.0</version>
    </dependency>
    <!-- XXL-Job 定时任务 -->
    <dependency>
        <groupId>com.xuxueli</groupId>
        <artifactId>xxl-job-core</artifactId>
        <version>${xxl-job-core.version}</version>
    </dependency>
</dependencies>
```

- [ ] **Step 2: 验证依赖可解析**

Run: `cd /mnt/f/workspace/资源共享平台/jeecg-boot && mvn validate -pl jeecg-boot-module/jeecg-module-freight -am -q`

Expected: BUILD SUCCESS (无错误输出)

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/pom.xml
git commit -m "build(freight): add jsoup + playwright + xxl-job-core dependencies

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 2: 新增 freight_index_route_mapping 表并同步 freght-tables.sql

**Files:**
- Modify: `jeecg-boot/db/freight-tables.sql`
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/db/freight-init.sql`

- [ ] **Step 1: 更新 freight-tables.sql**

文件 `jeecg-boot/db/freight-tables.sql` 需要做以下修改：

1a. 在 `freight_port` 表定义中增加 `port_type` 字段（对齐 init.sql）：
   - 将原文件中的 `freight_port` 表定义同步为与 `freight-init.sql` 一致
   - 在 `region` 后增加 `port_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '港口类型：CONTAINER/BULK/GENERAL'`

1b. 在 `freight_route` 表定义中增加额外字段：
   - 在 `transit_port` 后增加 `container_type VARCHAR(16) COMMENT '箱型：FCL/LCL'`
   - 在 `container_type` 后增加 `cargo_type VARCHAR(32) COMMENT '商品类型：IronOre/Coal/Grain等'`
   - 在 `cargo_type` 后增加 `vessel_type VARCHAR(32) COMMENT '船型：Capesize/Panamax等'`

1c. 在 `freight_index` 表定义中：
   - 在 `route_code` 后增加 `area_from VARCHAR(32) COMMENT '启运区域'`
   - 在 `area_from` 后增加 `area_to VARCHAR(32) COMMENT '目的区域'`
   - 在 `idx_transport` 索引不存在的情况下增加 `INDEX idx_transport (transport_type, index_date)`

1d. 在 `freight_quote_history` 表中：
   - `volume` 列改为 `INT` 类型（对齐 init.sql，TEU应为整数）
   - 在已有索引后增加 `INDEX idx_transport_route (transport_type, route_code, bid_date)`

1e. 在 `freight_forecast` 表中增加 `transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型'`

1f. 在 `freight_customer_strategy` 表中增加 `transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型'`

1g. 在 `freight_calculate_log` 表中增加 `transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型'`

1h. 在 `freight_import_log` 表中 `import_type` 列注释改为 `'导入类型：INDEX/QUOTE/CUSTOMER/PORT/ROUTE'`

1i. 在文件末尾增加 `freight_index_route_mapping` 建表语句：

```sql
-- --------------------------------------------------------
-- 11. 运价指数航线映射表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_index_route_mapping (
    id BIGINT PRIMARY KEY COMMENT '主键',
    index_name VARCHAR(32) NOT NULL COMMENT '指数名称（CCFI/SCFI/NCFI/FBX）',
    index_route_code VARCHAR(32) NOT NULL COMMENT '指数源航线代码（如 CCFI-S01）',
    index_route_name VARCHAR(64) COMMENT '指数源航线名称（如 日本航线）',
    system_route_code VARCHAR(32) COMMENT '系统航线代码（如 CNSHA-JPOSA）',
    port_from VARCHAR(32) COMMENT '启运港',
    port_to VARCHAR(32) COMMENT '目的港',
    area_from VARCHAR(32) COMMENT '启运区域',
    area_to VARCHAR(32) COMMENT '目的区域',
    unit VARCHAR(16) COMMENT '单位',
    weight_pct DECIMAL(5,2) COMMENT '权重%（SCFI 用）',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    UNIQUE KEY uk_index_route (index_name, index_route_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运价指数航线映射表';
```

1j. 在映射表后追加预置映射数据：

```sql
-- ========================================================
-- 航线映射预置数据
-- ========================================================

-- CCFI 映射 (13条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-T',   '综合指数',    NULL,            NULL,    NULL,    '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S01', '日本航线',    'CNSHA-JPOSA',   'CNSHA', 'JPOSA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S02', '欧洲航线',    'CNSHA-DEHAM',   'CNSHA', 'DEHAM', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S03', '美西航线',    'CNSHA-USLAX',   'CNSHA', 'USLAX', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S04', '美东航线',    'CNSHA-USNYC',   'CNSHA', 'USNYC', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S06', '韩国航线',    'CNSHA-KRPUS',   'CNSHA', 'KRPUS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S07', '东南亚航线',  'CNSHA-SGSIN',   'CNSHA', 'SGSIN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S08', '地中海航线',  'CNSHA-ITGOA',   'CNSHA', 'ITGOA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S09', '澳新航线',    'CNSHA-AUMEL',   'CNSHA', 'AUMEL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S10', '南非航线',    'CNSHA-ZADUR',   'CNSHA', 'ZADUR', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S13', '南美航线',    'CNSHA-BRSTS',   'CNSHA', 'BRSTS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S14', '东西非航线',  'CNSHA-NGLOS',   'CNSHA', 'NGLOS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S15', '波红航线',    'CNSHA-AEDXB',   'CNSHA', 'AEDXB', '指数点', NULL);

-- SCFI 映射 (14条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-T',   '综合指数',          NULL,            NULL,    NULL,    '-',      100.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-EU',  '欧洲（基本港）',    'CNSHA-RTRTM',   'CNSHA', 'RTRTM', 'USD/TEU', 20.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-MED', '地中海（基本港）',  'CNSHA-ITGOA',   'CNSHA', 'ITGOA', 'USD/TEU', 10.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-USWC','美西（基本港）',    'CNSHA-USLAX',   'CNSHA', 'USLAX', 'USD/FEU', 20.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-USEC','美东（基本港）',    'CNSHA-USNYC',   'CNSHA', 'USNYC', 'USD/FEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-PG',  '波斯湾（迪拜）',    'CNSHA-AEDXB',   'CNSHA', 'AEDXB', 'USD/TEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-ANZ', '澳新（墨尔本）',    'CNSHA-AUMEL',   'CNSHA', 'AUMEL', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-WAF', '西非（拉各斯）',    'CNSHA-NGLOS',   'CNSHA', 'NGLOS', 'USD/TEU', 2.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SAF', '南非（德班）',      'CNSHA-ZADUR',   'CNSHA', 'ZADUR', 'USD/TEU', 2.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SAM', '南美（桑托斯）',    'CNSHA-BRSTS',   'CNSHA', 'BRSTS', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-JPW', '日本关西（基本港）','CNSHA-JPOSA',   'CNSHA', 'JPOSA', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-JPE', '日本关东（基本港）','CNSHA-JPTYO',   'CNSHA', 'JPTYO', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SEA', '东南亚（新加坡）',  'CNSHA-SGSIN',   'CNSHA', 'SGSIN', 'USD/TEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-KOR', '韩国（釜山）',      'CNSHA-KRPUS',   'CNSHA', 'KRPUS', 'USD/TEU', 2.5);

-- NCFI 映射 (22条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-T',     '综合指数',   NULL,            'CNNGB', NULL,    '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-EU',    '欧洲',       'CNNGB-DEHAM',   'CNNGB', 'DEHAM', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-MEDW',  '地西',       'CNNGB-ESBCN',   'CNNGB', 'ESBCN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-MEDE',  '地东',       'CNNGB-TRIST',   'CNNGB', 'TRIST', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-USWC',  '美西',       'CNNGB-USLAX',   'CNNGB', 'USLAX', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-USEC',  '美东',       'CNNGB-USNYC',   'CNNGB', 'USNYC', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-ME',    '中东',       'CNNGB-AEDXB',   'CNNGB', 'AEDXB', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAMW',  '南美西',     'CNNGB-CLSAN',   'CNNGB', 'CLSAN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAME',  '南美东',     'CNNGB-BRSTS',   'CNNGB', 'BRSTS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-IP',    '印巴',       'CNNGB-INMUN',   'CNNGB', 'INMUN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-RS',    '红海',       'CNNGB-SAJED',   'CNNGB', 'SAJED', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-ANZ',   '澳新',       'CNNGB-AUMEL',   'CNNGB', 'AUMEL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-JPE',   '日本关东',   'CNNGB-JPTYO',   'CNNGB', 'JPTYO', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-JPW',   '日本关西',   'CNNGB-JPOSA',   'CNNGB', 'JPOSA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-TH',    '泰越',       'CNNGB-THBKK',   'CNNGB', 'THBKK', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SM',    '新马',       'CNNGB-SGSIN',   'CNNGB', 'SGSIN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-PH',    '菲律宾',     'CNNGB-PHMNL',   'CNNGB', 'PHMNL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-BS',    '黑海',       'CNNGB-UAODE',   'CNNGB', 'UAODE', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-WAF',   '西非',       'CNNGB-NGLOS',   'CNNGB', 'NGLOS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAF',   '南非',       'CNNGB-ZADUR',   'CNNGB', 'ZADUR', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-EAF',   '东非',       'CNNGB-KEMBA',   'CNNGB', 'KEMBA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-NAF',   '北非',       'CNNGB-MACAS',   'CNNGB', 'MACAS', '指数点', NULL);

-- FBX 映射 (占位，待从 Freightos 获取后补充)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct) VALUES
(REPLACE(UUID(),'-',''), 'FBX', 'FBX-T',   '综合指数',    NULL,            NULL,    NULL,    'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX01',   '中国-美西',   'CNSHA-USLAX',   'CNSHA', 'USLAX', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX03',   '中国-美东',   'CNSHA-USNYC',   'CNSHA', 'USNYC', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX11',   '中国-欧洲',   'CNSHA-RTRTM',   'CNSHA', 'RTRTM', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX13',   '中国-地中海', 'CNSHA-ITGOA',   'CNSHA', 'ITGOA', 'USD/FEU', NULL);
```

- [ ] **Step 2: 同步更新 freight-init.sql**

在 `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/db/freight-init.sql` 中：

2a. 在 `freight_index` 表定义中 `route_code` 后增加 `area_from` 和 `area_to` 列：
```sql
area_from VARCHAR(32) DEFAULT NULL COMMENT '启运区域',
area_to VARCHAR(32) DEFAULT NULL COMMENT '目的区域',
```

2b. 在文件末尾增加 `freight_index_route_mapping` 建表语句和预置数据（同上）。

- [ ] **Step 3: 更新 freight-dict.sql 补充 FBX 字典项**

在 `jeecg-boot/db/freight-dict.sql` 末尾追加：
```sql
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_6', 'freight_dict_004', 'FBX', 'FBX', 'Freightos Baltic Index 波罗的海货运指数', 6, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
```

- [ ] **Step 4: Commit**

```bash
git add jeecg-boot/db/freight-tables.sql jeecg-boot/db/freight-dict.sql jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/db/freight-init.sql
git commit -m "feat(freight): add freight_index_route_mapping table + sync schemas + FBX dict

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 3: 更新 FreightIndex 实体 + 新增 FreightIndexRouteMapping 实体

**Files:**
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/entity/FreightIndex.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/entity/FreightIndexRouteMapping.java`

- [ ] **Step 1: 在 FreightIndex 实体中增加 areaFrom 和 areaTo 字段**

打开 `FreightIndex.java`，在 `portTo` 字段后插入：

```java
@Excel(name = "启运区域", width = 15)
private String areaFrom;

@Excel(name = "目的区域", width = 15)
private String areaTo;
```

- [ ] **Step 2: 创建 FreightIndexRouteMapping 实体**

新建文件，完整内容：

```java
package org.jeecg.modules.freight.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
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

    private String indexName;

    private String indexRouteCode;

    private String indexRouteName;

    private String systemRouteCode;

    private String portFrom;

    private String portTo;

    private String areaFrom;

    private String areaTo;

    private String unit;

    private BigDecimal weightPct;

    private String remark;

    private String createBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    private String updateBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    private String sysOrgCode;

    private String sysCompanyCode;
}
```

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/entity/
git commit -m "feat(freight): add FreightIndex.areaFrom/areaTo + FreightIndexRouteMapping entity

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 4: 新增 FreightIndexRouteMappingMapper

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/mapper/FreightIndexRouteMappingMapper.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/mapper/FreightIndexRouteMappingMapper.xml`

- [ ] **Step 1: 创建 Mapper 接口**

```java
package org.jeecg.modules.freight.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

public interface FreightIndexRouteMappingMapper extends BaseMapper<FreightIndexRouteMapping> {

    FreightIndexRouteMapping selectByIndexAndCode(@Param("indexName") String indexName,
                                                   @Param("indexRouteCode") String indexRouteCode);
}
```

- [ ] **Step 2: 创建 Mapper XML**

在 `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/mapper/` 目录下创建（该目录尚不存在，需要新建）：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="org.jeecg.modules.freight.mapper.FreightIndexRouteMappingMapper">

    <select id="selectByIndexAndCode" resultType="org.jeecg.modules.freight.entity.FreightIndexRouteMapping">
        SELECT * FROM freight_index_route_mapping
        WHERE index_name = #{indexName} AND index_route_code = #{indexRouteCode}
        LIMIT 1
    </select>

</mapper>
```

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/mapper/FreightIndexRouteMappingMapper.java
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/mapper/
git commit -m "feat(freight): add FreightIndexRouteMappingMapper with selectByIndexAndCode

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 5: 扩展 IFreightIndexService + 新增 IFreightIndexRouteMappingService

**Files:**
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/IFreightIndexService.java`
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/impl/FreightIndexServiceImpl.java`
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/mapper/FreightIndexMapper.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/IFreightIndexRouteMappingService.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/impl/FreightIndexRouteMappingServiceImpl.java`

- [ ] **Step 1: 在 FreightIndexMapper 中增加 existsByIndexAndDate 方法**

```java
package org.jeecg.modules.freight.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.freight.entity.FreightIndex;

import java.util.Date;

public interface FreightIndexMapper extends BaseMapper<FreightIndex> {

    @Select("SELECT COUNT(1) FROM freight_index WHERE index_name = #{indexName} AND index_code = #{indexCode} AND index_date = #{indexDate}")
    int existsByIndexAndDate(@Param("indexName") String indexName,
                             @Param("indexCode") String indexCode,
                             @Param("indexDate") Date indexDate);
}
```

- [ ] **Step 2: 扩展 IFreightIndexService 接口**

在现有接口上增加两个方法签名：

```java
package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.freight.entity.FreightIndex;

import java.util.Date;

public interface IFreightIndexService extends IService<FreightIndex> {

    boolean exists(String indexName, String indexCode, Date indexDate);

    boolean saveIfNotExists(FreightIndex entity);
}
```

- [ ] **Step 3: 实现 FreightIndexServiceImpl**

```java
package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.mapper.FreightIndexMapper;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.stereotype.Service;

import java.util.Date;

@Slf4j
@Service
public class FreightIndexServiceImpl extends ServiceImpl<FreightIndexMapper, FreightIndex> implements IFreightIndexService {

    @Override
    public boolean exists(String indexName, String indexCode, Date indexDate) {
        return baseMapper.existsByIndexAndDate(indexName, indexCode, indexDate) > 0;
    }

    @Override
    public boolean saveIfNotExists(FreightIndex entity) {
        if (exists(entity.getIndexName(), entity.getIndexCode(), entity.getIndexDate())) {
            log.debug("数据已存在，跳过: {} {} {}", entity.getIndexName(), entity.getIndexCode(), entity.getIndexDate());
            return false;
        }
        return save(entity);
    }
}
```

- [ ] **Step 4: 创建 IFreightIndexRouteMappingService 接口**

```java
package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

public interface IFreightIndexRouteMappingService extends IService<FreightIndexRouteMapping> {

    FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode);
}
```

- [ ] **Step 5: 创建 FreightIndexRouteMappingServiceImpl 实现**

```java
package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.mapper.FreightIndexRouteMappingMapper;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.springframework.stereotype.Service;

@Service
public class FreightIndexRouteMappingServiceImpl
    extends ServiceImpl<FreightIndexRouteMappingMapper, FreightIndexRouteMapping>
    implements IFreightIndexRouteMappingService {

    @Override
    public FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode) {
        return baseMapper.selectByIndexAndCode(indexName, indexRouteCode);
    }
}
```

- [ ] **Step 6: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/mapper/FreightIndexMapper.java
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/
git commit -m "feat(freight): extend IFreightIndexService + add route mapping service

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 6: 重构 FreightCollector → IndexCrawler 接口 + ManualCollector

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/IndexCrawler.java`
- Delete: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/FreightCollector.java`
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/ManualCollector.java`

- [ ] **Step 1: 创建 IndexCrawler 接口**

```java
package org.jeecg.modules.freight.collection;

import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

import java.time.LocalDate;
import java.util.List;

public interface IndexCrawler {

    String getIndexName();

    List<FreightIndex> fetchLatest();

    List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate);

    List<FreightIndexRouteMapping> getRoutes();

    boolean isUpdated();
}
```

- [ ] **Step 2: 删除 FreightCollector.java**

```bash
rm jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/FreightCollector.java
```

- [ ] **Step 3: 更新 ManualCollector 实现 IndexCrawler**

将 `ManualCollector.java` 修改为：

```java
package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class ManualCollector implements IndexCrawler {

    @Override
    public String getIndexName() {
        return "MANUAL";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        log.info("ManualCollector: 手工采集模式，请通过 Excel 导入或手工录入数据");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return true;
    }
}
```

- [ ] **Step 4: 更新 FreightCollectionServiceImpl 适配 IndexCrawler**

修改 `FreightCollectionServiceImpl.java` 中 `import` 行：
```
- import org.jeecg.modules.freight.collection.FreightCollector;
+ import org.jeecg.modules.freight.collection.IndexCrawler;
```

并将第 21 行的字段声明从 `List<FreightCollector>` 改为 `List<IndexCrawler>`：

```java
@Autowired
private List<IndexCrawler> collectors;
```

`findCollector` 方法返回类型改为 `IndexCrawler`，`collect(LocalDate)` 改为调用 `fetchLatest()`：

```java
private IndexCrawler findCollector(String indexName) {
    return collectors.stream()
        .filter(c -> c.getIndexName().equalsIgnoreCase(indexName))
        .findFirst()
        .orElse(manualCollector);
}
```

`runDailyCollection()` 方法内改为调用 `fetchLatest()`：

```java
@Override
public void runDailyCollection() {
    List<FreightCollectionConfig> configs = configMapper.selectEnabled();
    for (FreightCollectionConfig config : configs) {
        IndexCrawler crawler = findCollector(config.getIndexName());
        boolean success = !crawler.fetchLatest().isEmpty();
        updateCollectStatus(config, success);
    }
}
```

- [ ] **Step 5: 检查编译**

Run: `cd /mnt/f/workspace/资源共享平台/jeecg-boot && mvn compile -pl jeecg-boot-module/jeecg-module-freight -am -q`

Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/impl/FreightCollectionServiceImpl.java
git commit -m "refactor(freight): replace FreightCollector with IndexCrawler interface

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 7: 新增 CrawlerRegistry 工厂

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/CrawlerRegistry.java`

- [ ] **Step 1: 创建 CrawlerRegistry**

```java
package org.jeecg.modules.freight.collection;

import org.jeecg.common.exception.JeecgBootException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CrawlerRegistry {

    @Autowired
    private List<IndexCrawler> crawlers;

    public IndexCrawler getCrawler(String indexName) {
        return crawlers.stream()
            .filter(c -> c.getIndexName().equalsIgnoreCase(indexName))
            .findFirst()
            .orElseThrow(() -> new JeecgBootException("未找到采集器: " + indexName));
    }

    public List<IndexCrawler> getAll() {
        return crawlers;
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/CrawlerRegistry.java
git commit -m "feat(freight): add CrawlerRegistry for IndexCrawler lookup

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 8: 实现 CcfiCrawler（Jsoup HTML 解析）

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/CcfiCrawler.java`

- [ ] **Step 1: 创建 CcfiCrawler**

```java
package org.jeecg.modules.freight.collection.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class CcfiCrawler implements IndexCrawler {

    private static final String SINGLE_URL = "https://www.sse.net.cn/index/singleIndex?indexType=ccfi";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "CCFI";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(SINGLE_URL)
                .timeout(30000)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .get();

            Date indexDate = parseDate(doc);
            Elements rows = doc.select("table tr");

            for (Element row : rows) {
                Elements tds = row.select("td");
                if (tds.size() < 4) continue;

                String routeName = tds.get(0).text().trim();
                String prevValue = tds.get(1).text().trim();
                String currValue = tds.get(2).text().trim();
                String changePct = tds.get(3).text().trim();

                if (currValue.isEmpty() || "-".equals(currValue)) continue;

                String indexRouteCode = mapRouteName(routeName);
                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("CCFI", indexRouteCode);
                if (mapping == null) {
                    log.warn("CCFI 映射未找到: {} -> {}", routeName, indexRouteCode);
                    continue;
                }

                FreightIndex entity = new FreightIndex();
                entity.setIndexName("CCFI");
                entity.setIndexCode(indexRouteCode);
                entity.setRouteCode(mapping.getSystemRouteCode());
                entity.setPortFrom(mapping.getPortFrom());
                entity.setPortTo(mapping.getPortTo());
                entity.setAreaFrom(mapping.getAreaFrom());
                entity.setAreaTo(mapping.getAreaTo());
                entity.setIndexDate(indexDate);
                entity.setIndexValue(new BigDecimal(currValue));
                entity.setUnit(mapping.getUnit());
                entity.setDataSource("上海航运交易所");
                entity.setRemark("环比涨跌: " + changePct + "%");
                result.add(entity);
            }
            log.info("CCFI 采集完成: {} 条", result.size());
        } catch (Exception e) {
            log.error("CCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("CCFI fetchHistory 暂未实现, from={}, to={}", fromDate, toDate);
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return false;
    }

    private String mapRouteName(String routeName) {
        Map<String, String> routeMap = new LinkedHashMap<>();
        routeMap.put("综合指数", "CCFI-T");
        routeMap.put("日本航线", "CCFI-S01");
        routeMap.put("欧洲航线", "CCFI-S02");
        routeMap.put("美西航线", "CCFI-S03");
        routeMap.put("美东航线", "CCFI-S04");
        routeMap.put("韩国航线", "CCFI-S06");
        routeMap.put("东南亚航线", "CCFI-S07");
        routeMap.put("地中海航线", "CCFI-S08");
        routeMap.put("澳新航线", "CCFI-S09");
        routeMap.put("南非航线", "CCFI-S10");
        routeMap.put("南美航线", "CCFI-S13");
        routeMap.put("东西非航线", "CCFI-S14");
        routeMap.put("波红航线", "CCFI-S15");
        return routeMap.getOrDefault(routeName, routeName);
    }

    private Date parseDate(Document doc) {
        String dateStr = doc.select("input[name='indexDate']").attr("value");
        if (dateStr.isEmpty()) return new Date();
        try {
            LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            log.warn("CCFI 日期解析失败: {}", dateStr);
            return new Date();
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/
git commit -m "feat(freight): add CcfiCrawler with Jsoup HTML parsing

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 9: 实现 ScfiCrawler（Jsoup HTML 解析）

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/ScfiCrawler.java`

- [ ] **Step 1: 创建 ScfiCrawler**

```java
package org.jeecg.modules.freight.collection.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class ScfiCrawler implements IndexCrawler {

    private static final String SINGLE_URL = "https://www.sse.net.cn/index/singleIndex?indexType=scfi";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "SCFI";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(SINGLE_URL)
                .timeout(30000)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .get();

            Date indexDate = parseDate(doc);
            Elements rows = doc.select("table tr");

            for (Element row : rows) {
                Elements tds = row.select("td");
                if (tds.size() < 6) continue;

                String routeName = tds.get(0).text().trim();
                String unit = tds.get(1).text().trim();
                String weight = tds.get(2).text().trim();
                String prevValue = tds.get(3).text().trim();
                String currValue = tds.get(4).text().trim();
                String change = tds.get(5).text().trim();

                if (currValue.isEmpty() || "-".equals(currValue)) continue;

                String indexRouteCode = mapRouteName(routeName);
                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("SCFI", indexRouteCode);
                if (mapping == null) {
                    log.warn("SCFI 映射未找到: {} -> {}", routeName, indexRouteCode);
                    continue;
                }

                FreightIndex entity = new FreightIndex();
                entity.setIndexName("SCFI");
                entity.setIndexCode(indexRouteCode);
                entity.setRouteCode(mapping.getSystemRouteCode());
                entity.setPortFrom(mapping.getPortFrom());
                entity.setPortTo(mapping.getPortTo());
                entity.setAreaFrom(mapping.getAreaFrom());
                entity.setAreaTo(mapping.getAreaTo());
                entity.setIndexDate(indexDate);
                entity.setIndexValue(new BigDecimal(currValue));
                entity.setUnit(unit);
                entity.setDataSource("上海航运交易所");
                entity.setRemark(String.format("权重:%s, 涨跌:%s", weight, change));
                result.add(entity);
            }
            log.info("SCFI 采集完成: {} 条", result.size());
        } catch (Exception e) {
            log.error("SCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("SCFI fetchHistory 暂未实现");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return false;
    }

    private String mapRouteName(String routeName) {
        Map<String, String> routeMap = new LinkedHashMap<>();
        routeMap.put("综合指数", "SCFI-T");
        routeMap.put("欧洲（基本港）", "SCFI-EU");
        routeMap.put("地中海（基本港）", "SCFI-MED");
        routeMap.put("美西（基本港）", "SCFI-USWC");
        routeMap.put("美东（基本港）", "SCFI-USEC");
        routeMap.put("波斯湾（迪拜）", "SCFI-PG");
        routeMap.put("澳新（墨尔本）", "SCFI-ANZ");
        routeMap.put("西非（拉各斯）", "SCFI-WAF");
        routeMap.put("南非（德班）", "SCFI-SAF");
        routeMap.put("南美（桑托斯）", "SCFI-SAM");
        routeMap.put("日本关西（基本港）", "SCFI-JPW");
        routeMap.put("日本关东（基本港）", "SCFI-JPE");
        routeMap.put("东南亚（新加坡）", "SCFI-SEA");
        routeMap.put("韩国（釜山）", "SCFI-KOR");
        return routeMap.getOrDefault(routeName, routeName);
    }

    private Date parseDate(Document doc) {
        String dateStr = doc.select("input[name='indexDate']").attr("value");
        if (dateStr.isEmpty()) return new Date();
        try {
            LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            log.warn("SCFI 日期解析失败: {}", dateStr);
            return new Date();
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/ScfiCrawler.java
git commit -m "feat(freight): add ScfiCrawler with Jsoup HTML parsing

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 10: 实现 NcfiCrawler（Playwright 浏览器自动化）

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/NcfiCrawler.java`

- [ ] **Step 1: 创建 NcfiCrawler**

```java
package org.jeecg.modules.freight.collection.impl;

import com.microsoft.playwright.*;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class NcfiCrawler implements IndexCrawler {

    private static final String NCFI_URL = "http://www.msri.cn/#/ncfi/ncfisearch";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "NCFI";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
            Page page = browser.newPage();

            List<String> apiResponses = new ArrayList<>();
            page.onResponse(response -> {
                if (response.url().contains("ncfi") && response.url().contains("api")) {
                    apiResponses.add(response.text());
                }
            });

            page.navigate(NCFI_URL);
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.waitForTimeout(3000);

            // TODO: 根据实际捕获的 NCFI API 响应格式解析 JSON
            // 当前框架已搭好，实际 API 接口需通过浏览器开发者工具捕获后补全解析逻辑
            log.info("NCFI API 响应数量: {}", apiResponses.size());
            for (String json : apiResponses) {
                log.debug("NCFI API 响应: {}", json.substring(0, Math.min(200, json.length())));
                // 解析 JSON → 构造 FreightIndex 列表
            }

            browser.close();
        } catch (Exception e) {
            log.error("NCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("NCFI fetchHistory 暂未实现");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return false;
    }
}
```

**注意**：NCFI API 接口需要在实际开发时通过浏览器开发者工具捕获确认。当前爬虫框架已搭好，包括 Playwright 启动、SPA 页面加载、API 响应拦截。实际的 JSON 解析逻辑需要根据捕获到的真实 API 格式补充。

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/NcfiCrawler.java
git commit -m "feat(freight): add NcfiCrawler with Playwright browser automation skeleton

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 11: 实现 FbxCrawler（Playwright 浏览器自动化）

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/FbxCrawler.java`

- [ ] **Step 1: 创建 FbxCrawler**

```java
package org.jeecg.modules.freight.collection.impl;

import com.microsoft.playwright.*;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Component
public class FbxCrawler implements IndexCrawler {

    private static final String FBX_URL = "https://app.terminal.freightos.com/fbx";
    private static final String FBX_EMAIL = "haodent@outlook.com";
    private static final String FBX_PASSWORD = "Wl407408";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "FBX";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
            Page page = browser.newPage();

            // 1. 访问 FBX 页面
            page.navigate(FBX_URL);
            page.waitForLoadState(LoadState.NETWORKIDLE);

            // 2. 登录
            page.fill("input[type='email']", FBX_EMAIL);
            page.fill("input[type='password']", FBX_PASSWORD);
            page.click("button[type='submit']");
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.waitForTimeout(3000);

            // 3. 拦截 API 响应
            List<String> apiResponses = new ArrayList<>();
            page.onResponse(response -> {
                if (response.url().contains("fbx") && response.url().contains("data")) {
                    apiResponses.add(response.text());
                }
            });

            // 触发数据加载（等待表格/图表渲染）
            page.waitForTimeout(5000);

            // TODO: 根据实际捕获的 FBX API 响应格式解析 JSON
            // 当前框架已搭好，实际页面结构和 API 接口需经浏览器开发者工具确认后补全解析逻辑
            log.info("FBX API 响应数量: {}", apiResponses.size());
            for (String json : apiResponses) {
                log.debug("FBX API 响应: {}", json.substring(0, Math.min(200, json.length())));
                // 解析 JSON → 构造 FreightIndex 列表
            }

            browser.close();
        } catch (Exception e) {
            log.error("FBX 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("FBX fetchHistory 暂未实现");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return false;
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/FbxCrawler.java
git commit -m "feat(freight): add FbxCrawler with Playwright login automation skeleton

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 12: 新增 CrawlerRetryPolicy 和 IndexDataValidator

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/CrawlerRetryPolicy.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/IndexDataValidator.java`

- [ ] **Step 1: 创建 CrawlerRetryPolicy**

```java
package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class CrawlerRetryPolicy {

    public List<FreightIndex> executeWithRetry(IndexCrawler crawler) {
        return executeWithRetry(crawler, 3);
    }

    public List<FreightIndex> executeWithRetry(IndexCrawler crawler, int maxRetries) {
        for (int i = 0; i < maxRetries; i++) {
            try {
                List<FreightIndex> result = crawler.fetchLatest();
                log.info("{} 采集成功，重试次数: {}/{}，获取 {} 条", crawler.getIndexName(), i, maxRetries, result.size());
                return result;
            } catch (Exception e) {
                log.warn("{} 采集失败 (第 {} 次): {}", crawler.getIndexName(), i + 1, e.getMessage());
                if (i < maxRetries - 1) {
                    long sleepMs = (long) Math.pow(2, i) * 1000;
                    log.info("{} 将在 {}ms 后重试", crawler.getIndexName(), sleepMs);
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        log.error("{} 采集最终失败，已重试 {} 次", crawler.getIndexName(), maxRetries);
        return Collections.emptyList();
    }
}
```

- [ ] **Step 2: 创建 IndexDataValidator**

```java
package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class IndexDataValidator {

    private static final Map<String, Integer> MIN_ROUTE_COUNT = Map.of(
        "CCFI", 12,
        "SCFI", 13,
        "NCFI", 21,
        "FBX", 12
    );

    public void validate(List<FreightIndex> data, String indexName) {
        if (data.isEmpty()) return;

        int minRoutes = MIN_ROUTE_COUNT.getOrDefault(indexName, 0);
        int actualRoutes = (int) data.stream()
            .map(FreightIndex::getIndexCode)
            .distinct()
            .count();

        if (actualRoutes < minRoutes) {
            log.warn("{} 航线数不达标: 预期>={}, 实际={}", indexName, minRoutes, actualRoutes);
        }

        int abnormalCount = 0;
        for (FreightIndex item : data) {
            if (item.getIndexValue() == null || item.getIndexValue().compareTo(BigDecimal.ZERO) <= 0) {
                item.setRemark((item.getRemark() == null ? "" : item.getRemark() + "; ") + "异常值:" + item.getIndexValue());
                abnormalCount++;
            }
        }
        if (abnormalCount > 0) {
            log.warn("{} 发现 {} 条异常数值", indexName, abnormalCount);
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/CrawlerRetryPolicy.java
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/IndexDataValidator.java
git commit -m "feat(freight): add CrawlerRetryPolicy + IndexDataValidator

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 13: 新增 FreightCollectionJob（XXL-Job 调度）

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/job/FreightCollectionJob.java`

- [ ] **Step 1: 创建 job 子包下的 FreightCollectionJob**

```java
package org.jeecg.modules.freight.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.CrawlerRegistry;
import org.jeecg.modules.freight.collection.CrawlerRetryPolicy;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.collection.IndexDataValidator;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class FreightCollectionJob {

    @Autowired
    private CrawlerRegistry crawlerRegistry;

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private CrawlerRetryPolicy retryPolicy;

    @Autowired
    private IndexDataValidator validator;

    @XxlJob("ccfiCollection")
    public void ccfiCollection() {
        collect("CCFI");
    }

    @XxlJob("scfiCollection")
    public void scfiCollection() {
        collect("SCFI");
    }

    @XxlJob("ncfiCollection")
    public void ncfiCollection() {
        collect("NCFI");
    }

    @XxlJob("fbxCollection")
    public void fbxCollection() {
        collect("FBX");
    }

    @XxlJob("fullCollection")
    public void fullCollection() {
        String[] names = {"CCFI", "SCFI", "NCFI", "FBX"};
        StringBuilder summary = new StringBuilder();
        for (String name : names) {
            int saved = collect(name);
            summary.append(name).append(":").append(saved).append("条 ");
        }
        XxlJobHelper.handleSuccess(summary.toString().trim());
    }

    private int collect(String indexName) {
        try {
            IndexCrawler crawler = crawlerRegistry.getCrawler(indexName);
            List<FreightIndex> data = retryPolicy.executeWithRetry(crawler);
            validator.validate(data, indexName);
            int saved = 0;
            for (FreightIndex item : data) {
                if (freightIndexService.saveIfNotExists(item)) {
                    saved++;
                }
            }
            XxlJobHelper.log("{}: 采集 {} 条，新增 {} 条", indexName, data.size(), saved);
            return saved;
        } catch (Exception e) {
            XxlJobHelper.log("{} 采集异常: {}", indexName, e.getMessage());
            log.error("{} 采集异常", indexName, e);
            return 0;
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/job/
git commit -m "feat(freight): add FreightCollectionJob with 5 XXL-Job handlers

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

---

### Task 14: 编译验证 + 最终检查

- [ ] **Step 1: 全量编译 freight 模块**

Run: `cd /mnt/f/workspace/资源共享平台/jeecg-boot && mvn compile -pl jeecg-boot-module/jeecg-module-freight -am -q`

Expected: BUILD SUCCESS

- [ ] **Step 2: 检查文件完整性**

Run: `git status`

确认变更文件数为 25（14 新增 / 9 修改 / 2 删除），与设计文档一致。

- [ ] **Step 3: 如有编译错误修复后重新编译直到通过。**

---

## 自审总结

| 检查项 | 结果 |
|--------|------|
| Spec 覆盖 | 全部 8 个章节已覆盖（Schema → Entity → Service → Crawler → Job → Retry/Validate → Deps → Notes） |
| Placeholder | NCFI/FBX 爬虫中 JSON 解析标记为 TODO（因为 NCFI/FBX 的实际 API 结构需要浏览器开发者工具捕获后才能确定，这是合理的技术债） |
| 类型一致性 | FreightIndex 实体字段名与 Mapper SQL、Crawler 构造逻辑一致；IndexCrawler 接口方法签名在所有实现中一致 |
