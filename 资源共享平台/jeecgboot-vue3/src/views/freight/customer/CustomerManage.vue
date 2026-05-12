<template>
  <div>
    <PageWrapper title="客户档案">
      <a-card>
        <a-row :gutter="16" style="min-height: 600px;">
          <!-- 左侧：客户列表 -->
          <a-col :span="8" style="border-right: 1px solid #f0f0f0; padding-right: 16px;">
            <a-input-search
              v-model:value="searchText"
              placeholder="搜索客户名称/编码"
              @search="onSearch"
              style="margin-bottom: 12px;"
            />
            <a-button type="primary" block @click="handleAdd" style="margin-bottom: 12px;">
              + 新增客户
            </a-button>
            <div style="max-height: 600px; overflow-y: auto;">
              <a-card
                v-for="item in customerList"
                :key="item.id"
                size="small"
                :class="{ 'active-card': selectedId === item.id }"
                style="margin-bottom: 8px; cursor: pointer;"
                @click="handleSelect(item)"
              >
                <div style="font-weight: bold; font-size: 15px;">{{ item.customerName }}</div>
                <div style="color: #888; font-size: 12px; margin-top: 4px;">
                  {{ item.customerCode }} | {{ formatDict('freight_customer_type', item.customerType) }}
                </div>
                <div style="color: #888; font-size: 12px; margin-top: 2px;">
                  {{ item.contactPerson }} {{ item.phone }}
                </div>
              </a-card>
              <a-empty v-if="customerList.length === 0" description="暂无客户" />
            </div>
          </a-col>

          <!-- 右侧：详情/编辑 -->
          <a-col :span="16" style="padding-left: 16px;">
            <template v-if="currentCustomer">
              <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
                <h3 style="margin: 0;">{{ isEdit ? '编辑客户' : '客户详情' }}</h3>
                <a-space>
                  <a-button v-if="!isEdit" type="primary" @click="isEdit = true">编辑</a-button>
                  <a-button v-if="isEdit" @click="isEdit = false">取消</a-button>
                  <a-button v-if="isEdit" type="primary" @click="handleSave">保存</a-button>
                  <a-popconfirm title="确定删除该客户？" @confirm="handleDelete(currentCustomer.id)">
                    <a-button danger>删除</a-button>
                  </a-popconfirm>
                </a-space>
              </div>

              <a-form :model="formData" :label-col="{ span: 4 }" :wrapper-col="{ span: 18 }">
                <a-form-item label="客户编码" required>
                  <a-input v-model:value="formData.customerCode" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="客户名称" required>
                  <a-input v-model:value="formData.customerName" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="客户类型">
                  <JDictSelectTag
                    v-model:value="formData.customerType"
                    dictCode="freight_customer_type"
                    placeholder="请选择客户类型"
                    :disabled="!isEdit"
                  />
                </a-form-item>
                <a-form-item label="联系人">
                  <a-input v-model:value="formData.contactPerson" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="电话">
                  <a-input v-model:value="formData.phone" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="邮箱">
                  <a-input v-model:value="formData.email" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="所属行业">
                  <a-input v-model:value="formData.industry" :disabled="!isEdit" />
                </a-form-item>
                <a-form-item label="客户来源">
                  <a-input v-model:value="formData.source" :disabled="!isEdit" />
                </a-form-item>
              </a-form>
            </template>
            <a-empty v-else description="请选择左侧客户或新增" />
          </a-col>
        </a-row>
      </a-card>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { JDictSelectTag } from '/@/components/Form';
import { getCustomerList, addCustomer, editCustomer, deleteCustomer } from '/@/api/freight/customer';
import { defHttp } from '/@/utils/http/axios';
import { message } from 'ant-design-vue';

const searchText = ref('');
const customerList = ref<any[]>([]);
const selectedId = ref('');
const currentCustomer = ref<any>(null);
const isEdit = ref(false);
const formData = reactive<any>({});

const dictCache: Record<string, any[]> = {};

const formatDict = (dictCode: string, value: string) => {
  const items = dictCache[dictCode] || [];
  const item = items.find((i: any) => i.value === value);
  return item ? item.text : value;
};

const loadList = async () => {
  try {
    const params: any = { pageNo: 1, pageSize: 100 };
    if (searchText.value) {
      params.customerName = searchText.value;
    }
    const res = await getCustomerList(params);
    customerList.value = res.records || [];
    if (customerList.value.length > 0 && !selectedId.value) {
      handleSelect(customerList.value[0]);
    }
  } catch (error) {
    console.error('加载客户列表失败', error);
  }
};

const onSearch = () => {
  selectedId.value = '';
  currentCustomer.value = null;
  loadList();
};

const handleSelect = (item: any) => {
  selectedId.value = item.id;
  currentCustomer.value = item;
  isEdit.value = false;
  Object.assign(formData, { ...item });
};

const handleAdd = () => {
  selectedId.value = '';
  currentCustomer.value = { customerType: 'DIRECT' };
  isEdit.value = true;
  Object.keys(formData).forEach((key) => delete formData[key]);
  Object.assign(formData, { customerType: 'DIRECT' });
};

const handleSave = async () => {
  if (!formData.customerCode || !formData.customerName) {
    message.warning('客户编码和名称不能为空');
    return;
  }
  try {
    if (formData.id) {
      await editCustomer(formData);
      message.success('编辑成功');
    } else {
      await addCustomer(formData);
      message.success('新增成功');
    }
    isEdit.value = false;
    await loadList();
    const found = customerList.value.find((i) => i.customerCode === formData.customerCode);
    if (found) {
      handleSelect(found);
    }
  } catch (error) {
    message.error('保存失败');
  }
};

const handleDelete = async (id: string) => {
  try {
    await deleteCustomer(id);
    message.success('删除成功');
    selectedId.value = '';
    currentCustomer.value = null;
    await loadList();
  } catch (error) {
    message.error('删除失败');
  }
};

onMounted(async () => {
  try {
    const res = await defHttp.get({ url: '/sys/dict/getDictItems/freight_customer_type' });
    if (Array.isArray(res)) {
      dictCache['freight_customer_type'] = res.map((item: any) => ({
        value: item.value,
        text: item.text || item.label,
      }));
    }
  } catch (e) {
    console.error('加载字典失败', e);
  }
  loadList();
});
</script>

<style scoped>
.active-card {
  border-color: #1890ff;
  background-color: #e6f7ff;
}
</style>
