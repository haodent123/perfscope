<template>
  <div>
    <PageWrapper title="报价测算器">
      <a-card>
        <a-tabs>
          <a-tab-pane key="verify" tab="验证报价">
            <p>验证报价合理性（四期实现）</p>
          </a-tab-pane>
          <a-tab-pane key="reverse" tab="反推报价">
            <p>根据成本反推建议报价（四期实现）</p>
          </a-tab-pane>
        </a-tabs>
      </a-card>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { PageWrapper } from '/@/components/Page';
</script>
