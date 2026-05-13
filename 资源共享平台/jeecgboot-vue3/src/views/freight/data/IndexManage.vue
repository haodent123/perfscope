<template>
  <div>
    <PageWrapper title="指数管理">
      <a-card>
        <!-- 筛选栏 -->
        <a-form :model="queryParam" style="margin-bottom: 16px;">
          <a-row :gutter="16">
            <a-col :span="6">
              <a-form-item label="指数名称" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <JDictSelectTag
                  v-model:value="queryParam.indexName"
                  dictCode="freight_index_name"
                  placeholder="请选择指数名称"
                />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="航线" :label-col="{ span: 6 }" :wrapper-col="{ span: 18 }">
                <a-input v-model:value="queryParam.routeCode" placeholder="航线代码" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="运输类型" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <JDictSelectTag
                  v-model:value="queryParam.transportType"
                  dictCode="freight_transport_type"
                  placeholder="请选择"
                />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="日期" :label-col="{ span: 5 }" :wrapper-col="{ span: 19 }">
                <a-range-picker v-model:value="dateRange" format="YYYY-MM-DD" style="width: 100%;" />
              </a-form-item>
            </a-col>
          </a-row>
          <a-row>
            <a-col :span="24" style="text-align: right;">
              <a-button type="primary" @click="loadData">查询</a-button>
              <a-button style="margin-left: 8px;" @click="resetQuery">重置</a-button>
            </a-col>
          </a-row>
        </a-form>

        <!-- 操作栏 -->
        <div style="margin-bottom: 16px;">
          <a-button type="primary" @click="handleAdd">新增</a-button>
          <a-upload
            :customRequest="handleImport"
            :showUploadList="false"
            accept=".xlsx,.xls"
            style="display: inline-block; margin-left: 8px;"
          >
            <a-button>导入Excel</a-button>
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
            <template v-else-if="column.dataIndex === 'indexValue'">
              <span style="font-weight: bold;">{{ record.indexValue }}</span>
            </template>
          </template>
        </a-table>
      </a-card>

      <!-- 新增/编辑弹窗 -->
      <a-modal v-model:open="modalVisible" :title="modalTitle" @ok="handleModalOk" @cancel="handleModalCancel" width="600px">
        <a-form :model="modalForm" :label-col="{ span: 5 }" :wrapper-col="{ span: 17 }">
          <a-form-item label="指数名称">
            <JDictSelectTag v-model:value="modalForm.indexName" dictCode="freight_index_name" placeholder="请选择" />
          </a-form-item>
          <a-form-item label="指数代码">
            <a-input v-model:value="modalForm.indexCode" placeholder="如 SCFI" />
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
          <a-form-item label="指数日期">
            <a-date-picker v-model:value="modalForm.indexDate" format="YYYY-MM-DD" style="width: 100%;" />
          </a-form-item>
          <a-form-item label="指数值">
            <a-input-number v-model:value="modalForm.indexValue" style="width: 100%;" :precision="2" />
          </a-form-item>
          <a-form-item label="单位">
            <a-input v-model:value="modalForm.unit" placeholder="如 USD/TEU" />
          </a-form-item>
          <a-form-item label="数据来源">
            <a-input v-model:value="modalForm.dataSource" placeholder="数据来源" />
          </a-form-item>
        </a-form>
      </a-modal>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { JDictSelectTag } from '/@/components/Form';
import { getIndexList, addIndex, editIndex, deleteIndex, importIndex } from '/@/api/freight/index';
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

const columns = [
  { title: '指数名称', dataIndex: 'indexName', width: 100 },
  { title: '指数代码', dataIndex: 'indexCode', width: 100 },
  { title: '航线', dataIndex: 'routeCode', width: 120 },
  { title: '日期', dataIndex: 'indexDate', width: 110 },
  { title: '数值', dataIndex: 'indexValue', width: 100, align: 'right' },
  { title: '单位', dataIndex: 'unit', width: 100 },
  { title: '数据来源', dataIndex: 'dataSource', width: 140 },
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
    const res = await getIndexList(params);
    dataSource.value = res.records || [];
    pagination.total = res.total || 0;
  } catch (error) {
    console.error('加载指数数据失败', error);
  } finally {
    loading.value = false;
  }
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
const modalTitle = ref('新增指数');
const modalForm = reactive<any>({});

const handleAdd = () => {
  modalTitle.value = '新增指数';
  Object.keys(modalForm).forEach((k) => delete modalForm[k]);
  modalForm.transportType = 'CONTAINER';
  modalForm.unit = 'USD/TEU';
  modalVisible.value = true;
};

const handleEdit = (record: any) => {
  modalTitle.value = '编辑指数';
  Object.assign(modalForm, { ...record });
  if (record.indexDate) {
    modalForm.indexDate = dayjs(record.indexDate);
  }
  modalVisible.value = true;
};

const handleModalOk = async () => {
  const data = { ...modalForm };
  if (data.indexDate) {
    data.indexDate = dayjs(data.indexDate).format('YYYY-MM-DD');
  }
  try {
    if (data.id) {
      await editIndex(data);
      message.success('编辑成功');
    } else {
      await addIndex(data);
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
    await deleteIndex(id);
    message.success('删除成功');
    loadData();
  } catch (error) {
    message.error('删除失败');
  }
};

const handleImport = async ({ file }: any) => {
  try {
    await importIndex(file);
    message.success('导入成功');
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
