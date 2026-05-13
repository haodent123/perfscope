<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">联系我们</h2>
        <p class="section-desc">我们在上海、南通、广州、日本均有团队，欢迎随时联系</p>
      </div>
      <div class="contact-wrap">
        <div class="contact-form-wrap">
          <h3>在线咨询</h3>
          <form class="contact-form" @submit.prevent="submitForm">
            <div class="form-row">
              <div class="form-group">
                <label>姓名 *</label>
                <input v-model="form.name" type="text" placeholder="请输入您的姓名" required />
              </div>
              <div class="form-group">
                <label>公司名称</label>
                <input v-model="form.company" type="text" placeholder="请输入公司名称" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>联系电话 *</label>
                <input v-model="form.phone" type="tel" placeholder="请输入联系电话" required />
              </div>
              <div class="form-group">
                <label>邮箱</label>
                <input v-model="form.email" type="email" placeholder="请输入邮箱地址" />
              </div>
            </div>
            <div class="form-group">
              <label>咨询内容 *</label>
              <select v-model="form.type" required>
                <option value="">请选择咨询类型</option>
                <option>AI机器人出海方案</option>
                <option>传统外贸出海</option>
                <option>跨境直邮服务</option>
                <option>仓配一体</option>
                <option>港到港干线运输</option>
                <option>企业合作</option>
                <option>其他</option>
              </select>
            </div>
            <div class="form-group">
              <label>详细说明</label>
              <textarea
                v-model="form.detail"
                rows="4"
                placeholder="请描述您的货物类型、目的地、发货量等信息，便于我们为您定制方案"
              />
            </div>
            <YButton preset="primary" tag="button" class="btn-full">提交咨询</YButton>
          </form>
        </div>
        <div class="contact-info-wrap">
          <h3>联系方式</h3>
          <div class="contact-branches">
            <div v-for="(branch, index) in branches" :key="index" class="contact-branch">
              <h4>{{ branch.name }}</h4>
              <p v-for="(line, li) in branch.lines" :key="li">{{ line }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import YButton from './YButton.vue'

const form = reactive({
  name: '',
  company: '',
  phone: '',
  email: '',
  type: '',
  detail: '',
})

const branches = [
  {
    name: '🏢 上海总部',
    lines: ['📍 上海市XXX区XXX路XXX号', '📞 400-XXX-XXXX', '✉️ info@yisuglobal.com', '🕐 周一至周五 9:00-18:00'],
  },
  {
    name: '🏢 南通运营中心',
    lines: ['📍 南通市XXX区XXX路XXX号', '📞 0513-XXXX-XXXX'],
  },
  {
    name: '🏢 广州分公司',
    lines: ['📍 广州市XXX区XXX路XXX号', '📞 020-XXXX-XXXX'],
  },
  {
    name: '🏢 日本翼速',
    lines: ['📍 大阪市XXX区XXX町X-X', '📞 +81-XX-XXXX-XXXX'],
  },
]

function submitForm() {
  // UI only, no real submission
  alert('感谢您的咨询，我们的客服人员将尽快与您联系！')
}
</script>

<style scoped>
.section {
  padding: 64px 0;
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
}

.section-header {
  text-align: center;
  margin-bottom: 48px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary, #fff);
  margin: 0 0 12px;
}

.section-desc {
  color: var(--text-secondary, #a0a0a0);
  font-size: 16px;
  margin: 0;
}

.contact-wrap {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 32px;
}

.contact-form-wrap,
.contact-info-wrap {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 28px;
}

.contact-form-wrap h3,
.contact-info-wrap h3 {
  color: var(--text-primary, #fff);
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 20px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  color: var(--text-secondary, #a0a0a0);
  font-size: 13px;
  margin-bottom: 6px;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-sm, 4px);
  color: var(--text-primary, #fff);
  padding: 10px 12px;
  font-size: 14px;
  box-sizing: border-box;
}

.form-group input::placeholder,
.form-group textarea::placeholder {
  color: var(--text-secondary, #a0a0a0);
}

.form-group select {
  appearance: auto;
  color: var(--text-primary, #fff);
}

.form-group select option {
  background: var(--bg-card, #1a1a1a);
  color: var(--text-primary, #fff);
}

.btn-full {
  width: 100%;
  display: inline-flex;
}

.contact-branches {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.contact-branch {
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border-color, #333);
}

.contact-branch:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.contact-branch h4 {
  color: var(--text-primary, #fff);
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 8px;
}

.contact-branch p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

@media (max-width: 900px) {
  .contact-wrap {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .section-desc {
    font-size: 14px;
  }

  .form-row {
    grid-template-columns: 1fr;
  }

  .contact-form-wrap,
  .contact-info-wrap {
    padding: 20px;
  }
}
</style>
