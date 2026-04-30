<template>
  <div class="diagram-wrapper" :class="{ disabled }">
    <div class="cube" :style="cubeStyle">
      <div class="face front"></div>
      <div class="face back"></div>
      <div class="face left"></div>
      <div class="face right"></div>
      <div class="face top"></div>
      <div class="face bottom"></div>
    </div>
    <div v-if="disabled" class="overlay">
      <span>不可</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  rotationX?: number
  rotationY?: number
  rotationZ?: number
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  rotationX: 0,
  rotationY: 0,
  rotationZ: 0,
  disabled: false,
})

const cubeStyle = computed(() => ({
  transform: `rotateX(${props.rotationX}deg) rotateY(${props.rotationY}deg) rotateZ(${props.rotationZ}deg)`,
}))
</script>

<style scoped lang="scss">
$size: 24px;
$half: $size / 2;

.diagram-wrapper {
  position: relative;
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f5f5;
  border: 1px solid #ddd;
  perspective: 200px;

  &.disabled {
    .cube {
      filter: grayscale(100%);
    }
  }
}

.cube {
  position: relative;
  width: $size;
  height: $size;
  transform-style: preserve-3d;
}

.face {
  position: absolute;
  width: $size;
  height: $size;
  background: rgba(0, 123, 255, 0.7);
  border: 1px solid #0056b3;
  box-sizing: border-box;
}

.disabled .face {
  background: #ccc;
  border-color: #999;
}

.front {
  transform: translateZ($half);
}

.back {
  transform: rotateY(180deg) translateZ($half);
}

.left {
  transform: rotateY(-90deg) translateZ($half);
}

.right {
  transform: rotateY(90deg) translateZ($half);
}

.top {
  transform: rotateX(90deg) translateZ($half);
}

.bottom {
  transform: rotateX(-90deg) translateZ($half);
}

.overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 0, 0, 0.3);

  span {
    color: #eee;
    font-size: 12px;
    font-weight: bold;
    text-shadow: 0 0 2px rgba(0, 0, 0, 0.5);
  }
}
</style>
