<template>
  <select :value="modelValue" @change="$emit('update:modelValue', ($event.target as HTMLSelectElement).value)">
    <option v-for="c in CURRENCIES" :key="c" :value="c">{{ c }}</option>
  </select>
</template>

<script setup lang="ts">
import { CURRENCIES } from '@/utils/constants'

defineProps<{ modelValue: string }>()
defineEmits(['update:modelValue'])
</script>
