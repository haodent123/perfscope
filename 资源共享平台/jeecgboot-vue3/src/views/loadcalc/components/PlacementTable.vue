<template>
  <table class="table-base">
    <thead>
      <tr>
        <th>#</th><th>Cargo</th><th>X</th><th>Y</th><th>Z</th><th>L</th><th>W</th><th>H</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="(p, i) in placements" :key="i">
        <td>{{ i + 1 }}</td>
        <td>{{ p.cargoName || p.cargoId }}</td>
        <td>{{ formatNumber(p.posX) }}</td>
        <td>{{ formatNumber(p.posY) }}</td>
        <td>{{ formatNumber(p.posZ) }}</td>
        <td>{{ formatNumber(p.length) }}</td>
        <td>{{ formatNumber(p.width) }}</td>
        <td>{{ formatNumber(p.height) }}</td>
      </tr>
    </tbody>
  </table>
</template>

<script setup lang="ts">
import { formatNumber } from '@/utils/helpers'

defineProps<{ placements: any[] }>()
</script>
