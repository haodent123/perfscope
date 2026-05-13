<template>
  <div>
    <PageWrapper title="采集配置">
      <a-card>
        <!-- 筛选栏 -->
        <a-form :model="queryParam" style="margin-bottom: 16px;">
          <a-row :gutter="16">
            <a-col :span="6">
              <a-form-item label="指数名称" :label-col="{ span: 7 }" :wrapper-col="{ span: 17 }">
                <JDictSelectTag
                  v-model:value="queryParam.indexName"
                  dictCode="freight_index_name"
                  placeholder="请选择"
                />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="状态" :label-col="{ span: 6 }" :wrapper-col="{ span: 18 }">
                <a-select v-model:value="queryParam.enabled" placeholder="全部" allowClear>
                  <a-select-option :value="1">启用</a-select-option>
                  <a-select-option :value="0">禁用</a-select-option>
                </a-select>
              </a-form-item>
            </a-col>
            <a-col :span="12" style="text-align: right;">
              <a-button type="primary" @click="loadData">查询</a-button>
              <a-button style="margin-left: 8px;" @click="resetQuery">重置</a-button>
            </a-col>
          </a-row>
        </a-form>

        <!-- 操作栏 -->
        <div style="margin-bottom: 16px;">
          <a-button type="primary" @click="handleAdd">新增</a-button>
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
            <template v-if="column.dataIndex === 'enabled'">
              <a-tag :color="record.enabled === 1 ? 'green' : 'default'">
                {{ record.enabled === 1 ? '启用' : '禁用' }}
              </a-tag>
            </template>
            <template v-else-if="column.dataIndex === 'lastCollectStatus'">
              <a-tag v-if="record.lastCollectStatus === 'SUCCESS'" color="green">成功</a-tag>
              <a-tag v-else-if="record.lastCollectStatus === 'FAIL'" color="red">失败</a-tag>
              <span v-else style="color: #999;">--</span>
            </template>
            <template v-else-if="column.dataIndex === 'action'">
              <a-space>
                <a-button type="link" size="small" @click="handleTrigger(record)">立即采集</a-button>
                <a-button type="link" size="small" @click="handleEdit(record)">编辑</a-button>
                <a-popconfirm title="确定删除？" @confirm="handleDelete(record.id)">
                  <a-button type="link" danger size="small">删除</a-button>
                </a-popconfirm>
              </a-space>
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
          <a-form-item label="来源地址">
            <a-input v-model:value="modalForm.sourceUrl" placeholder="如 https://www.sse.net.cn" />
          </a-form-item>
          <a-form-item label="采集类型">
            <a-select v-model:value="modalForm.collectType" placeholder="请选择">
              <a-select-option value="HTTP">HTTP</a-select-option>
              <a-select-option value="HTML_PARSE">HTML解析</a-select-option>
              <a-select-option value="BROWSER">浏览器自动化</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="Cron表达式">
            <a-input v-model:value="modalForm.cronExpr" placeholder="如 0 30 17 ? * FRI" />
          </a-form-item>
          <a-form-item label="是否启用">
            <a-radio-group v-model:value="modalForm.enabled">
              <a-radio :value="1">启用</a-radio>
              <a-radio :value="0">禁用</a-radio>
            </a-radio-group>
          </a-form-item>
          <a-form-item label="配置JSON">
            <a-textarea v-model:value="modalForm.configJson" :rows="3" placeholder='{"key":"value"}' />
          </a-form-item>
          <a-form-item label="备注">
            <a-textarea v-model:value="modalForm.remark" :rows="2" placeholder="备注说明" />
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
import {
  getCollectionConfigList,
  addCollectionConfig,
  editCollectionConfig,
  deleteCollectionConfig,
  triggerCollection,
  exportCollectionConfig,
} from '/@/api/freight/collectionConfig';
import { message } from 'ant-design-vue';

const queryParam = reactive<any>({});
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
  { title: '来源地址', dataIndex: 'sourceUrl', width: 200, ellipsis: true },
  { title: '采集类型', dataIndex: 'collectType', width: 100 },
  { title: 'Cron表达式', dataIndex: 'cronExpr', width: 140 },
  { title: '状态', dataIndex: 'enabled', width: 80, align: 'center' },
  { title: '上次采集时间', dataIndex: 'lastCollectTime', width: 160 },
  { title: '上次状态', dataIndex: 'lastCollectStatus', width: 80, align: 'center' },
  { title: '备注', dataIndex: 'remark', width: 150, ellipsis: true },
  { title: '操作', dataIndex: 'action', width: 200, fixed: 'right' },
];

const loadData = async () => {
  loading.value = true;
  try {
    const params: any = {
      pageNo: pagination.current,
      pageSize: pagination.pageSize,
      ...queryParam,
    };
    const res = await getCollectionConfigList(params);
    dataSource.value = res.records || [];
    pagination.total = res.total || 0;
  } catch (error) {
    console.error('加载采集配置失败', error);
  } finally {
    loading.value = false;
  }
};

const resetQuery = () => {
  Object.keys(queryParam).forEach((k) => delete queryParam[k]);
  pagination.current = 1;
  loadData();
};

const handleTableChange = (pag: any) => {
  pagination.current = pag.current;
  pagination.pageSize = pag.pageSize;
  loadData();
};

const modalVisible = ref(false);
const modalTitle = ref('新增配置');
const modalForm = reactive<any>({});

const handleAdd = () => {
  modalTitle.value = '新增配置';
  Object.keys(modalForm).forEach((k) => delete modalForm[k]);
  modalForm.enabled = 1;
  modalForm.collectType = 'HTTP';
  modalVisible.value = true;
};

const handleEdit = (record: any) => {
  modalTitle.value = '编辑配置';
  Object.assign(modalForm, { ...record });
  modalVisible.value = true;
};

const handleModalOk = async () => {
  const data = { ...modalForm };
  try {
    if (data.id) {
      await editCollectionConfig(data);
      message.success('编辑成功');
    } else {
      await addCollectionConfig(data);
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
    await deleteCollectionConfig(id);
    message.success('删除成功');
    loadData();
  } catch (error) {
    message.error('删除失败');
  }
};

const handleTrigger = async (record: any) => {
  if (!record.indexName) {
    message.warning('指数名称为空，无法触发采集');
    return;
  }
  try {
    message.loading(`正在采集 ${record.indexName}...`, 0);
    const res = await triggerCollection(record.indexName);
    message.destroy();
    if (res.success) {
      message.success(res.result || '采集完成');
      loadData();
    } else {
      message.error(res.message || '采集失败');
    }
  } catch (error: any) {
    message.destroy();
    message.error(error.message || '采集失败');
  }
};

const handleExport = () => {
  message.info('导出功能开发中');
};

onMounted(() => {
  loadData();
});
</script>
