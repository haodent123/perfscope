<template>
  <table class="table-base cargo-list">
    <thead>
      <tr>
        <th>箱子名称</th>
        <th>长度</th>
        <th>宽度</th>
        <th>高度</th>
        <th>数量</th>
        <th>重量/件(kg)</th>
        <th>重量总计(kg)</th>
        <th>体积(m³)</th>
        <th>颜色</th>
        <th>旋转允许</th>
        <th>堆叠(顶部)</th>
        <th>堆叠(底部)</th>
        <th>包含在装载中</th>
        <th></th>
      </tr>
    </thead>
    <tbody>
      <CargoItemRow
        v-for="(item, idx) in items"
        :key="item.id"
        v-model="items[idx]"
        :unit="unit"
        @update:modelValue="$emit('update', $event.id ?? item.id, $event)"
        @remove="$emit('remove', item.id)"
      />
    </tbody>
  </table>
</template>

<script setup lang="ts">
import CargoItemRow from './CargoItemRow.vue'
import type { CargoResponse } from '@/api/cargo'

defineProps<{
  items: CargoResponse[]
  unit: string
}>()

defineEmits(['update', 'remove'])
</script>

<style scoped lang="scss">
.cargo-list {
  margin-top: var(--space-md);
}
</style>
