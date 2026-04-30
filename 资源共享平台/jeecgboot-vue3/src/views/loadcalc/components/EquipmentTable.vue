<script setup lang="ts">
import EquipmentTableRow from './EquipmentTableRow.vue'
import type { EquipmentResponse } from '@/api/equipment'

interface Props {
  equipments: EquipmentResponse[]
  scale?: { length: number; width: number; height: number }
  showTara?: boolean
}

const props = defineProps<Props>()

defineEmits<{
  (e: 'update', id: string, data: EquipmentResponse): void
  (e: 'remove', id: string): void
}>()
</script>

<template>
  <table class="equipment-table">
    <thead>
      <tr>
        <th class="col-name">货柜名称</th>
        <th class="col-door">门的放置位置</th>
        <th>长度(厘米)</th>
        <th>宽度(厘米)</th>
        <th>高度(厘米)</th>
        <th>门宽度(厘米)</th>
        <th>门高度(厘米)</th>
        <th>最大有效载荷(千克)</th>
        <th v-if="showTara">皮重(千克)</th>
        <th class="col-action">操作</th>
      </tr>
    </thead>
    <tbody>
      <EquipmentTableRow
        v-for="eq in props.equipments"
        :key="eq.id"
        :equipment="eq"
        :scale="scale"
        :show-tara="showTara"
        @update="$emit('update', eq.id, $event)"
        @remove="$emit('remove', eq.id)"
      />
    </tbody>
  </table>
</template>

<style scoped lang="scss">
.equipment-table {
  width: 100%;
  min-width: 1100px;
  border-collapse: collapse;

  th,
  td {
    border: 1px solid #ddd;
    padding: 8px;
    font-size: 14px;
  }

  th {
    background: #f8f9fa;
    text-align: left;
  }

  .col-name {
    min-width: 160px;
  }

  .col-door {
    min-width: 110px;
  }

  .col-action {
    min-width: 50px;
    text-align: center;
  }
}
</style>
