# 税费明细页设计说明

## 1. 目标

在现有 JEECG + JSP + EasyUI 项目中新增一个独立菜单页面，用于展示税单列表、税单详情和货物清单详情。页面整体结构、筛选区和交互方式尽量贴近用户提供的截图，其中“同步税单数据”按钮先保留入口，不实现后端同步逻辑。

## 2. 范围

本次设计范围包括：

- 新增一个独立菜单入口，进入税费明细页
- 顶部状态切换、工具栏、查询区
- 中部税单宽表列表
- 下部税单完整详情区
- 下部货物清单明细表
- 主表与详情联动

本次明确不做：

- “同步税单数据”后端功能
- 超出当前字段映射之外的支付/银行业务逻辑
- 与外部系统实时同步

## 3. 页面结构

页面采用上下分区布局，整体接近截图中的税单管理界面。

### 3.1 顶部状态区

页面左上角提供两个状态切换入口：

- 未支付
- 已支付

状态切换通过 `transStatus` 过滤主列表数据。页面首次进入默认展示“未支付”。

### 3.2 顶部工具栏

状态区右侧保留如下操作按钮，顺序按截图风格排列：

- 刷新
- 查看税单详情
- 同步税单数据
- 导出
- 打印

约束如下：

- `刷新`：重新加载主列表，并清空下方详情区
- `查看税单详情`：要求选中一条记录，聚焦或刷新下方详情区，不额外弹窗
- `同步税单数据`：只保留按钮和交互入口，不实现业务逻辑
- `导出`：导出当前筛选结果或当前列表
- `打印`：打印当前选中税单详情或当前页面

### 3.3 顶部查询区

顶部右侧保留两组查询条件，并允许组合查询。

第一组为银行扣款时间区间查询：

- 开始时间：`taxDate_begin`
- 结束时间：`taxDate_end`

映射字段：

- `taxDate`：银行扣款时间

第二组为下拉框加文本框查询：

- 下拉框查询类型
- 文本框关键字
- 查询按钮

下拉框固定选项：

- 报关单号，对应 `entryId`
- 税费单号，对应 `taxvouNo`
- 提运单号，对应 `billNo`

查询规则：

- 未选择查询类型时默认按 `entryId`
- 文本为空时，仅按状态和扣款日期查询
- 文本非空时，对所选字段执行模糊匹配
- 状态切换、时间区间、关键字查询三者可叠加

## 4. 页面布局细节

### 4.1 主列表区域

主列表位于页面上半部分，采用 JEECG `t:datagrid` 宽表形式，整体视觉接近截图中的表格列表。

主列表字段按支付状态分两套展示方案。

#### 未支付列表字段

未支付列表不展示支付完成后才有意义的支付相关字段。展示字段如下：

- `taxId`：税费单序号
- `entryId`：报关单号
- `taxvouNo`：税费单号
- `taxTypeName`：税费种类
- `billNo`：提运单号
- `contrNo`：合同号
- `declPort`：申报关区
- `declPortStr`：备案关区
- `tradeCode`：收发货单位编码
- `tradeName`：收发货单位名称
- `agentName`：申报单位名称
- `iEPortStr`：进出口岸
- `iEDateStr`：进/出口日期
- `iEFlagName`：进出口标志
- `goodsName`：主要商品名称
- `realTax`：支付金额
- `limitDateStr`：缴款期限
- `printDateStr`：税单开征日期
- `genDateStr`：税单生成时间
- `transStatus`：支付状态

#### 已支付列表字段

已支付列表在未支付字段基础上，增加支付相关字段。展示字段如下：

- `taxId`：税费单序号
- `entryId`：报关单号
- `taxvouNo`：税费单号
- `taxTypeName`：税费种类
- `billNo`：提运单号
- `contrNo`：合同号
- `payType`：支付方式
- `paybkName`：支付银行
- `createUser`：支付操作员帐号
- `taxDate`：银行扣款时间
- `declPort`：申报关区
- `declPortStr`：备案关区
- `tradeCode`：收发货单位编码
- `tradeName`：收发货单位名称
- `agentName`：申报单位名称
- `iEPortStr`：进出口岸
- `iEDateStr`：进/出口日期
- `iEFlagName`：进出口标志
- `goodsName`：主要商品名称
- `realTax`：支付金额
- `limitDateStr`：缴款期限
- `printDateStr`：税单开征日期
- `genDateStr`：税单生成时间
- `transStatus`：支付状态

说明：

- 列表字段以截图中的“宽表查看效率”为目标，不在列表中塞入全部字段
- 超长文本字段允许设置固定宽度和 tooltip
- 支付状态列建议使用中文标签展示，如“未支付”“已支付”
- 状态切换时，除查询条件切换外，列表列定义也同步切换

### 4.2 税单详情区域

详情区域位于主列表下方。选中主列表任意一行后，立即刷新详情区内容。

详情区采用表单式分组展示，建议按 3 列或 4 列 label/value 网格布局显示全部字段，便于在单页中完整查看。

详情区完整字段如下：

- `taxId`：税费单序号
- `entryId`：报关单号
- `billNo`：提运单号
- `taxTypeName`：税费种类
- `taxvouNo`：税费单号
- `printDateStr`：税单开征日期
- `tradeCode`：收发货单位编码
- `tradeName`：收发货单位名称
- `ownerCode`：消费使用单位/生产销售单位编码
- `ownerName`：消费使用单位/生产销售单位名称
- `agentCode`：申报单位编号
- `agentName`：申报单位名称
- `taxyRegNo`：纳税人识别号
- `declPort`：申报关区
- `declPortStr`：备案关区
- `cutModeName`：征免性质
- `tradeModeName`：监管方式
- `iEPortStr`：进出口岸
- `iEDateStr`：进/出口日期
- `iEFlagName`：进出口标志
- `goodsName`：主要商品名称
- `limitDateStr`：缴款期限
- `realTax`：支付金额
- `genDateStr`：税单生成时间
- `taxPntPayName`：税单打印缴款单位
- `transStatus`：支付状态
- `paybkName`：支付银行
- `createUser`：支付操作员帐号
- `taxDate`：银行扣款时间
- `contrNo`：合同号
- `payType`：支付方式

说明：

- `ownerCode`、`ownerName` 在文案上保留“消费使用单位/生产销售单位”说明
- `tradeCode` 和 `ownerCode`、`tradeName` 和 `ownerName` 虽然说明相近，仍分别保留展示
- `declPort` 与 `declPortStr` 同时展示，分别对应代码和值

### 4.3 货物清单详情区域

货物清单位于税单详情区下方，采用独立 `t:datagrid` 或 EasyUI datagrid 展示。数据按当前选中税单加载。

货物清单字段如下：

- `state`：多选框
- `code`：序号
- `goodsNo`：商品序号
- `codeTS`：税号
- `goodsName`：货名
- `valoremRate`：从价税率
- `qtyRate`：从量税率
- `tax`：税额

说明：

- 货物清单允许多选，但本次不设计批量业务操作
- `code` 可由前端行号生成，若后端已有该字段则优先用后端值

## 5. 交互规则

### 5.1 页面初始化

- 默认状态为“未支付”
- 默认加载主列表第一页
- 详情区和货物清单区初始为空，提示“请选择一条税单记录”

### 5.2 列表联动详情

- 单击主列表行后：
  - 加载当前税单完整详情
  - 加载当前税单对应货物清单
- 切换分页、重新查询或刷新时：
  - 若当前选中记录不存在，则清空详情区
- 在“未支付 / 已支付”之间切换时：
  - 主列表按对应状态重新查询
  - 主列表列定义按状态切换
  - 下方详情区清空，等待重新选择记录

### 5.3 查看税单详情按钮

- 未选择记录时提示“请选择一条税单记录”
- 选择记录后不跳转新页面，直接聚焦到下方详情区

### 5.4 同步税单数据按钮

- 仅保留按钮
- 可先提示“功能暂未开放”或不绑定实际事件

### 5.5 导出与打印

导出和打印优先复用项目现有 JEECG 列表工具能力：

- 导出：按当前查询条件导出主列表
- 打印：打印当前列表或当前详情区域

若当前模块暂无现成导出打印接口，可先实现按钮入口并预留后端接口位置。

## 6. 数据模型要求

税单主表实体需至少包含以下字段：

- `taxId`
- `entryId`
- `billNo`
- `taxTypeName`
- `taxvouNo`
- `printDateStr`
- `tradeCode`
- `tradeName`
- `ownerCode`
- `ownerName`
- `agentCode`
- `agentName`
- `taxyRegNo`
- `declPort`
- `declPortStr`
- `cutModeName`
- `tradeModeName`
- `iEPortStr`
- `iEDateStr`
- `iEFlagName`
- `goodsName`
- `limitDateStr`
- `realTax`
- `genDateStr`
- `taxPntPayName`
- `transStatus`
- `paybkName`
- `createUser`
- `taxDate`
- `contrNo`
- `payType`

货物清单实体需至少包含以下字段：

- `state`
- `code`
- `goodsNo`
- `codeTS`
- `goodsName`
- `valoremRate`
- `qtyRate`
- `tax`

## 7. 控制器与页面建议

建议在现有税务相关模块基础上扩展，而不是单独发明新的页面模式。优先复用现有 `ldctax` 模块风格：

- Controller 提供独立 `list` 页面入口
- 主列表使用 `datagrid` 接口
- 详情数据使用单条查询接口
- 货物清单使用按 `taxId` 或税单主键查询的子表接口

建议新增或扩展以下能力：

- 税费明细页 JSP
- 税单 datagrid 查询接口
- 税单详情接口
- 货物清单 datagrid 接口
- 菜单配置项

## 8. 错误处理

- 查询条件非法时，返回友好提示，不中断页面
- 无查询结果时，主列表显示空数据状态，下方详情区清空
- 主表记录存在但无货物清单时，货物清单表显示空表和提示
- 详情接口失败时，下方详情区展示加载失败提示

## 9. 测试与验收

最小验收标准如下：

- 菜单可进入税费明细页
- “未支付 / 已支付”切换可正确刷新列表
- “未支付”列表不展示 `paybkName`、`createUser`、`taxDate`、`payType`
- “已支付”列表展示 `paybkName`、`createUser`、`taxDate`、`payType`
- 银行扣款时间区间可筛选列表
- 下拉框 + 文本框可分别按 `entryId`、`taxvouNo`、`billNo` 查询
- 选中列表行后可正确联动税单详情和货物清单
- 页面整体布局与截图保持同类结构
- “同步税单数据”按钮存在但不要求后端实现

建议补充验证：

- 主列表字段顺序、宽度、文案符合业务使用习惯
- 日期字段格式统一
- 金额字段格式统一
- 空值显示策略一致

## 10. 实施边界与风险

- 截图中可能还存在少量未提供映射的列表列，本设计以当前已确认字段为准
- 若现有数据库或接口尚未包含 `transStatus`、`paybkName`、`taxDate`、`contrNo`、`payType`、`declPort` 等字段，则实现阶段需补实体、查询 SQL 或接口映射
- 若导出/打印缺少现成能力，实现阶段可先做功能占位，再二次补齐

## 11. 结论

本设计采用“独立菜单 + 顶部状态与查询 + 中部税单宽表 + 下部完整详情和货物清单”的实现方式，既能保持与截图一致的页面结构，也适合当前 JEECG 项目的技术栈和页面模式，能够在不实现“同步税单数据”业务逻辑的前提下完成可用页面。
