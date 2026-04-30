<script setup lang="ts">
import { reactive, watch, computed } from 'vue'
import type { EquipmentResponse } from '@/api/equipment'

interface Props {
  equipment: EquipmentResponse
  scale?: { length: number; width: number; height: number }
  showTara?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  scale: () => ({ length: 100, width: 100, height: 100 }),
  showTara: false,
})

const emit = defineEmits<{
  (e: 'update', data: EquipmentResponse): void
  (e: 'remove'): void
}>()

const data = reactive<EquipmentResponse>({ ...props.equipment })

watch(
  () => props.equipment,
  (newVal) => {
    Object.assign(data, newVal)
  },
  { deep: true }
)

function onChange() {
  emit('update', { ...data })
}

const scaledLength = computed(() => (props.equipment.length * props.scale.length) / 100)
const scaledWidth = computed(() => (props.equipment.width * props.scale.width) / 100)
const scaledHeight = computed(() => (props.equipment.height * props.scale.height) / 100)
const scaledDoorWidth = computed(() => (props.equipment.doorWidth * props.scale.width) / 100)
const scaledDoorHeight = computed(() => (props.equipment.doorHeight * props.scale.height) / 100)

const isScaled = computed(() =>
  props.scale.length !== 100 || props.scale.width !== 100 || props.scale.height !== 100
)

function updateScaledLength(value: number) {
  if (isScaled.value) return
  data.length = (value * 100) / props.scale.length
  onChange()
}

function updateScaledWidth(value: number) {
  if (isScaled.value) return
  data.width = (value * 100) / props.scale.width
  onChange()
}

function updateScaledHeight(value: number) {
  if (isScaled.value) return
  data.height = (value * 100) / props.scale.height
  onChange()
}

function updateScaledDoorWidth(value: number) {
  if (isScaled.value) return
  data.doorWidth = (value * 100) / props.scale.width
  onChange()
}

function updateScaledDoorHeight(value: number) {
  if (isScaled.value) return
  data.doorHeight = (value * 100) / props.scale.height
  onChange()
}
</script>

<template>
  <tr>
    <td>
      <input v-model="data.name" @change="onChange" />
    </td>
    <td>
      <select v-model="data.doorPlacement" @change="onChange">
        <option value="LEFT">左侧(默认)</option>
        <option value="TOP">顶部</option>
        <option value="NONE">无</option>
      </select>
    </td>
    <td>
      <input
        type="number"
        :value="scaledLength"
        :disabled="isScaled"
        @input="updateScaledLength(Number(($event.target as HTMLInputElement).value))"
      />
    </td>
    <td>
      <input
        type="number"
        :value="scaledWidth"
        :disabled="isScaled"
        @input="updateScaledWidth(Number(($event.target as HTMLInputElement).value))"
      />
    </td>
    <td>
      <input
        type="number"
        :value="scaledHeight"
        :disabled="isScaled"
        @input="updateScaledHeight(Number(($event.target as HTMLInputElement).value))"
      />
    </td>
    <td>
      <input
        type="number"
        :value="scaledDoorWidth"
        :disabled="isScaled"
        @input="updateScaledDoorWidth(Number(($event.target as HTMLInputElement).value))"
      />
    </td>
    <td>
      <input
        type="number"
        :value="scaledDoorHeight"
        :disabled="isScaled"
        @input="updateScaledDoorHeight(Number(($event.target as HTMLInputElement).value))"
      />
    </td>
    <td>
      <input type="number" v-model.number="data.maxPayload" @change="onChange" />
    </td>
    <td v-if="showTara">
      <input type="number" v-model.number="data.taraWeight" @change="onChange" />
    </td>
    <td>
      <button class="btn-danger" @click="emit('remove')">&times;</button>
    </td>
  </tr>
</template>

<style scoped lang="scss">
td {
  border: 1px solid #ddd;
  padding: 8px;
  font-size: 14px;
}

input,
select {
  width: 100%;
  padding: 4px;
  border: 1px solid #ccc;
  box-sizing: border-box;
}

select {
  border: 1px solid #ccc;
  min-width: 100px;
}

.btn-danger {
  color: #dc3545;
  background: none;
  border: none;
  font-size: 18px;
  cursor: pointer;
}
</style>
