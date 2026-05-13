<template>
  <div>
    <PageWrapper title="历史报价">
      <a-card>
        <!-- 统计卡片 -->
        <a-row :gutter="16" style="margin-bottom: 16px;">
          <a-col :span="6">
            <a-card size="small">
              <div style="text-align: center;">
                <div style="font-size: 24px; font-weight: bold; color: #1890ff;">{{ stats.total }}</div>
                <div style="color: #888;">总报价数</div>
              </div>
            </a-card>
          </a-col>
          <a-col :span="6">
            <a-card size="small">
              <div style="text-align: center;">
                <div style="font-size: 24px; font-weight: bold; color: #52c41a;">{{ stats.win }}</div>
                <div style="color: #888;">中标数</div>
              </div>
            </a-card>
          </a-col>
          <a-col :span="6">
            <a-card size="small">
              <div style="text-align: center;">
                <div style="font-size: 24px; font-weight: bold; color: #ff4d4f;">{{ stats.lose }}</div>
                <div style="color: #888;">未中标数</div>
              </div>
            </a-card>
          </a-col>
          <a-col :span="6">
            <a-card size="small">
              <div style="text-align: center;">
                <div style="font-size: 24px; font-weight: bold; color: #fa8c16;">{{ stats.rate }}%</div>
                <div style="color: #888;">中标率</div>
              </div>
            </a-card>
          </a-col>
        </a-row>

        <!-- 筛选栏 -->
        <a-form :model="queryParam" style="margin-bottom: 16px;">
          <a-row :gutter="16">
            <a-col :span="6">
              <a-form-item label="客户" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <a-input v-model:value="queryParam.customerName" placeholder="客户名称" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="航线" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <a-input v-model:value="queryParam.routeCode" placeholder="航线代码" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="启运港" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <a-input v-model:value="queryParam.portFrom" placeholder="港口代码" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="目的港" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <a-input v-model:value="queryParam.portTo" placeholder="港口代码" />
              </a-form-item>
            </a-col>
          </a-row>
          <a-row :gutter="16">
            <a-col :span="6">
              <a-form-item label="中标结果" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <JDictSelectTag
                  v-model:value="queryParam.bidResult"
                  dictCode="freight_bid_result"
                  placeholder="全部"
                />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item label="日期" :label-col="{ span: 4 }" :wrapper-col="{ span: 20 }">
                <a-range-picker v-model:value="dateRange" format="YYYY-MM-DD" style="width: 100%;" />
              </a-form-item>
            </a-col>
            <a-col :span="6" style="text-align: right;">
              <a-button type="primary" @click="loadData">查询</a-button>
              <a-button style="margin-left: 8px;" @click="resetQuery">重置</a-button>
            </a-col>
          </a-row>
        </a-form>

        <!-- 操作栏 -->
        <div style="margin-bottom: 16px;">
          <a-button type="primary" @click="handleAdd">新增</a-button>
          <a-upload
            :customRequest="handleImportPreview"
            :showUploadList="false"
            accept=".xlsx,.xls"
            style="display: inline-block; margin-left: 8px;"
          >
            <a-button>导入预览</a-button>
          </a-upload>
          <a-button style="margin-left: 8px;" @click="handleExport">导出Excel</a-button>
        </div>

        <!-- 表格 -->
        <a-table
          :columns="columns"
          :dataSource="dataSource"
          :pagination="pagination"
          :loading="loading"
          rowKey="id"
          @change="handleTableChange"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.dataIndex === 'action'">
              <a-space>
                <a-button type="link" size="small" @click="handleEdit(record)">编辑</a-button>
                <a-popconfirm title="确定删除？" @confirm="handleDelete(record.id)">
                  <a-button type="link" danger size="small">删除</a-button>
                </a-popconfirm>
              </a-space>
            </template>
            <template v-else-if="column.dataIndex === 'bidResult'">
              <a-tag :color="record.bidResult === 1 ? 'green' : 'red'">
                {{ record.bidResult === 1 ? '已中' : '未中' }}
              </a-tag>
            </template>
          </template>
        </a-table>
      </a-card>

      <!-- 新增/编辑弹窗 -->
      <a-modal v-model:open="modalVisible" :title="modalTitle" @ok="handleModalOk" @cancel="handleModalCancel" width="700px">
        <a-form :model="modalForm" :label-col="{ span: 5 }" :wrapper-col="{ span: 17 }">
          <a-form-item label="客户名称">
            <a-input v-model:value="modalForm.customerName" placeholder="客户名称" />
          </a-form-item>
          <a-form-item label="航线">
            <a-input v-model:value="modalForm.routeCode" placeholder="航线代码" />
          </a-form-item>
          <a-form-item label="启运港">
            <a-input v-model:value="modalForm.portFrom" placeholder="港口代码" />
          </a-form-item>
          <a-form-item label="目的港">
            <a-input v-model:value="modalForm.portTo" placeholder="港口代码" />
          </a-form-item>
          <a-form-item label="运输类型">
            <JDictSelectTag v-model:value="modalForm.transportType" dictCode="freight_transport_type" placeholder="请选择" />
          </a-form-item>
          <a-form-item label="成本价">
            <a-input-number v-model:value="modalForm.costPrice" style="width: 100%;" :precision="2" />
          </a-form-item>
          <a-form-item label="报价">
            <a-input-number v-model:value="modalForm.quotePrice" style="width: 100%;" :precision="2" />
          </a-form-item>
          <a-form-item label="中标结果">
            <JDictSelectTag v-model:value="modalForm.bidResult" dictCode="freight_bid_result" placeholder="请选择" />
          </a-form-item>
          <a-form-item label="投标日期">
            <a-date-picker v-model:value="modalForm.bidDate" format="YYYY-MM-DD" style="width: 100%;" />
          </a-form-item>
          <a-form-item label="货量">
            <a-input-number v-model:value="modalForm.volume" style="width: 100%;" :precision="2" />
          </a-form-item>
          <a-form-item label="货类">
            <a-input v-model:value="modalForm.cargoType" placeholder="货类" />
          </a-form-item>
        </a-form>
      </a-modal>

      <!-- 导入预览弹窗 -->
      <a-modal v-model:open="previewVisible" title="导入预览" width="800px" :footer="null">
        <a-alert
          v-if="previewData.warnings && previewData.warnings.length > 0"
          type="warning"
          :message="previewData.warnings.join('; ')"
          style="margin-bottom: 12px;"
        />
        <a-descriptions size="small" :column="3" style="margin-bottom: 12px;">
          <a-descriptions-item label="总行数">{{ previewData.totalRows }}</a-descriptions-item>
          <a-descriptions-item label="有效行"><span style="color: #52c41a;">{{ previewData.validRows }}</span></a-descriptions-item>
          <a-descriptions-item label="无效行"><span style="color: #ff4d4f;">{{ previewData.invalidRows }}</span></a-descriptions-item>
        </a-descriptions>
        <a-table
          :columns="previewColumns"
          :dataSource="previewData.previewData || []"
          size="small"
          :pagination="false"
          :scroll="{ y: 300 }"
        />
        <div style="margin-top: 12px; text-align: right;">
          <a-button @click="previewVisible = false">取消</a-button>
          <a-button type="primary" style="margin-left: 8px;" @click="handleConfirmImport">确认导入</a-button>
        </div>
      </a-modal>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { JDictSelectTag } from '/@/components/Form';
import { getQuoteList, addQuote, editQuote, deleteQuote, previewQuoteImport, confirmQuoteImport } from '/@/api/freight/quoteHistory';
import { message } from 'ant-design-vue';
import dayjs from 'dayjs';

const queryParam = reactive<any>({});
const dateRange = ref<any[]>([]);
const dataSource = ref<any[]>([]);
const loading = ref(false);
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`,
});

const stats = reactive({ total: 0, win: 0, lose: 0, rate: 0 });

const columns = [
  { title: '客户名称', dataIndex: 'customerName', width: 140 },
  { title: '航线', dataIndex: 'routeCode', width: 110 },
  { title: '启运港', dataIndex: 'portFrom', width: 90 },
  { title: '目的港', dataIndex: 'portTo', width: 90 },
  { title: '成本价', dataIndex: 'costPrice', width: 100, align: 'right' },
  { title: '报价', dataIndex: 'quotePrice', width: 100, align: 'right' },
  { title: '中标结果', dataIndex: 'bidResult', width: 90 },
  { title: '投标日期', dataIndex: 'bidDate', width: 110 },
  { title: '货量', dataIndex: 'volume', width: 80, align: 'right' },
  { title: '操作', dataIndex: 'action', width: 140, fixed: 'right' },
];

const loadData = async () => {
  loading.value = true;
  try {
    const params: any = {
      pageNo: pagination.current,
      pageSize: pagination.pageSize,
      ...queryParam,
    };
    if (dateRange.value && dateRange.value.length === 2) {
      params.periodStart = dayjs(dateRange.value[0]).format('YYYY-MM-DD');
      params.periodEnd = dayjs(dateRange.value[1]).format('YYYY-MM-DD');
    }
    const res = await getQuoteList(params);
    dataSource.value = res.records || [];
    pagination.total = res.total || 0;
    calculateStats(dataSource.value);
  } catch (error) {
    console.error('加载历史报价失败', error);
  } finally {
    loading.value = false;
  }
};

const calculateStats = (data: any[]) => {
  stats.total = data.length;
  stats.win = data.filter((i) => i.bidResult === 1).length;
  stats.lose = data.filter((i) => i.bidResult === 0).length;
  stats.rate = stats.total > 0 ? Math.round((stats.win / stats.total) * 100) : 0;
};

const resetQuery = () => {
  Object.keys(queryParam).forEach((k) => delete queryParam[k]);
  dateRange.value = [];
  pagination.current = 1;
  loadData();
};

const handleTableChange = (pag: any) => {
  pagination.current = pag.current;
  pagination.pageSize = pag.pageSize;
  loadData();
};

const modalVisible = ref(false);
const modalTitle = ref('新增报价');
const modalForm = reactive<any>({});

const handleAdd = () => {
  modalTitle.value = '新增报价';
  Object.keys(modalForm).forEach((k) => delete modalForm[k]);
  modalForm.transportType = 'CONTAINER';
  modalForm.bidResult = 0;
  modalVisible.value = true;
};

const handleEdit = (record: any) => {
  modalTitle.value = '编辑报价';
  Object.assign(modalForm, { ...record });
  if (record.bidDate) {
    modalForm.bidDate = dayjs(record.bidDate);
  }
  modalVisible.value = true;
};

const handleModalOk = async () => {
  const data = { ...modalForm };
  if (data.bidDate) {
    data.bidDate = dayjs(data.bidDate).format('YYYY-MM-DD');
  }
  try {
    if (data.id) {
      await editQuote(data);
      message.success('编辑成功');
    } else {
      await addQuote(data);
      message.success('新增成功');
    }
    modalVisible.value = false;
    loadData();
  } catch (error) {
    message.error('保存失败');
  }
};

const handleModalCancel = () => {
  modalVisible.value = false;
};

const handleDelete = async (id: string) => {
  try {
    await deleteQuote(id);
    message.success('删除成功');
    loadData();
  } catch (error) {
    message.error('删除失败');
  }
};

const previewVisible = ref(false);
const previewData = reactive<any>({ totalRows: 0, validRows: 0, invalidRows: 0, previewData: [], warnings: [] });
const previewColumns = [
  { title: '客户', dataIndex: 'customerName', width: 120 },
  { title: '航线', dataIndex: 'routeCode', width: 100 },
  { title: '成本价', dataIndex: 'costPrice', width: 90 },
  { title: '报价', dataIndex: 'quotePrice', width: 90 },
  { title: '中标', dataIndex: 'bidResult', width: 80 },
  { title: '日期', dataIndex: 'bidDate', width: 100 },
];

const handleImportPreview = async ({ file }: any) => {
  importFile.value = file;
  try {
    const res = await previewQuoteImport(file);
    Object.assign(previewData, res);
    previewVisible.value = true;
  } catch (error) {
    message.error('预览解析失败');
  }
};

const handleConfirmImport = async () => {
  try {
    await confirmQuoteImport(previewData.importId);
    message.success('导入成功');
    previewVisible.value = false;
    loadData();
  } catch (error) {
    message.error('导入失败');
  }
};

const handleExport = () => {
  message.info('导出功能开发中');
};

onMounted(() => {
  loadData();
});
</script>
