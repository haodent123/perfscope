<template>
  <div class="step-navigator">
    <button v-if="prev" class="btn-secondary" @click="goPrev">{{ $t('common.back') }}</button>
    <div class="spacer" />
    <button
      v-if="next && !nextDisabled"
      class="btn-next"
      :disabled="!canNext"
      @click="goNext"
    >{{ $t('common.next') }}</button>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const props = defineProps<{
  prev?: string
  next?: string
  canNext?: boolean
  nextDisabled?: boolean
  manualNext?: boolean
}>()

const emit = defineEmits<{
  next: []
}>()

const router = useRouter()

function goPrev() {
  if (props.prev) router.push(props.prev)
}

function goNext() {
  emit('next')
  if (!props.manualNext && props.next) {
    router.push(props.next)
  }
}
</script>

<style scoped lang="scss">
.step-navigator {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: var(--navigator-height);
  background: var(--color-bg);
  border-top: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-lg);
  z-index: 1000;

  .btn-next {
    padding: 8px 24px;
    border-radius: var(--border-radius);
    background: var(--color-success, #28a745);
    color: white;
    border: none;
    cursor: pointer;
    font-size: 14px;

    &:hover:not(:disabled) {
      background: #218838;
    }

    &:disabled {
      opacity: 0.6;
      cursor: not-allowed;
    }
  }
}
.spacer {
  flex: 1;
}
</style>
