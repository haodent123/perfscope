<template>
  <div>
    <PageWrapper title="运价趋势分析">
      <a-card>
        <a-tabs v-model:activeKey="activeKey">
          <a-tab-pane key="container" tab="集装箱">
            <p>集装箱运价趋势分析（二期实现）</p>
          </a-tab-pane>
          <a-tab-pane key="bulk" tab="干散货">
            <p>干散货运价趋势分析（二期实现）</p>
          </a-tab-pane>
        </a-tabs>
      </a-card>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { PageWrapper } from '/@/components/Page';

const activeKey = ref('container');
</script>
