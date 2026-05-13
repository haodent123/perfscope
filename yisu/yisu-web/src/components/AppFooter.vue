<template>
  <footer class="app-footer">
    <div class="footer-inner">
      <p class="copyright">
        &copy; {{ year }} 翼速国际物流. 保留所有权利.
      </p>
    </div>
  </footer>
</template>

<script setup lang="ts">
const year = new Date().getFullYear()
</script>

<style scoped>
.app-footer {
  background-color: var(--bg-card, #1a1a1a);
  border-top: 1px solid var(--border-color, #333);
  padding: 24px;
  text-align: center;
}

.copyright {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  margin: 0;
}
</style>
