<template>
  <footer class="footer">
    <div class="container">
      <div class="footer-main">
        <div class="footer-brand">
          <RouterLink to="/home" class="logo">
            <div class="logo-icon">
              <svg width="32" height="32" viewBox="0 0 40 40" fill="none">
                <path d="M20 2L36 11V29L20 38L4 29V11L20 2Z" fill="url(#footerLogoGrad)"/>
                <path d="M12 18L20 13L28 18L20 23L12 18Z" fill="white" opacity="0.9"/>
                <path d="M20 23V31M12 18L12 26M28 18L28 26" stroke="white" stroke-width="1.5" stroke-linecap="round"/>
                <defs>
                  <linearGradient id="footerLogoGrad" x1="4" y1="2" x2="36" y2="38" gradientUnits="userSpaceOnUse">
                    <stop stop-color="#1E40AF"/>
                    <stop offset="1" stop-color="#0EA5E9"/>
                  </linearGradient>
                </defs>
              </svg>
            </div>
            <div class="logo-text">
              <span class="logo-cn">翼速国际物流</span>
              <span class="logo-en">YISU GLOBAL LOGISTICS</span>
            </div>
          </RouterLink>
          <p class="footer-slogan">连接全球，加速出海</p>
          <div class="footer-contact">
            <p>📞 400-XXX-XXXX</p>
            <p>✉️ info@yisuglobal.com</p>
          </div>
          <div class="social-links">
            <a href="#" class="social-link" title="微信">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M8.691 2.188C3.891 2.188 0 5.476 0 9.53c0 2.212 1.17 4.203 3.002 5.55a.59.59 0 0 1 .213.665l-.39 1.48c-.019.07-.048.141-.048.213 0 .163.13.295.29.295a.326.326 0 0 0 .167-.054l1.903-1.114a.864.864 0 0 1 .717-.098 10.16 10.16 0 0 0 2.837.403c.276 0 .543-.027.811-.05-.857-2.578.157-4.972 1.932-6.446 1.703-1.415 3.882-1.98 5.853-1.838-.576-3.583-4.196-6.348-8.596-6.348zM5.785 5.991c.642 0 1.162.529 1.162 1.18a1.17 1.17 0 0 1-1.162 1.178A1.17 1.17 0 0 1 4.623 7.17c0-.651.52-1.18 1.162-1.18zm5.813 0c.642 0 1.162.529 1.162 1.18a1.17 1.17 0 0 1-1.162 1.178 1.17 1.17 0 0 1-1.162-1.178c0-.651.52-1.18 1.162-1.18zm5.34 2.867c-1.797-.052-3.746.512-5.28 1.786-1.72 1.428-2.687 3.72-1.78 6.22.942 2.453 3.666 4.229 6.884 4.229.826 0 1.622-.12 2.361-.336a.722.722 0 0 1 .598.082l1.584.926a.272.272 0 0 0 .14.047c.134 0 .24-.111.24-.247 0-.06-.023-.12-.038-.177l-.327-1.233a.582.582 0 0 1-.023-.156.49.49 0 0 1 .201-.398C23.024 18.48 24 16.82 24 14.98c0-3.21-2.931-5.837-7.06-6.088v-.034zm-2.01 3.479c.535 0 .969.44.969.982a.976.976 0 0 1-.969.983.976.976 0 0 1-.969-.983c0-.542.434-.982.97-.982zm4.844 0c.535 0 .969.44.969.982a.976.976 0 0 1-.969.983.976.976 0 0 1-.969-.983c0-.542.434-.982.969-.982z"/></svg>
            </a>
            <a href="#" class="social-link" title="LinkedIn">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M20.447 20.452h-3.554v-5.569c0-1.328-.027-3.037-1.852-3.037-1.853 0-2.136 1.445-2.136 2.939v5.667H9.351V9h3.414v1.561h.046c.477-.9 1.637-1.85 3.37-1.85 3.601 0 4.267 2.37 4.267 5.455v6.286zM5.337 7.433a2.062 2.062 0 0 1-2.063-2.065 2.064 2.064 0 1 1 2.063 2.065zm1.782 13.019H3.555V9h3.564v11.452zM22.225 0H1.771C.792 0 0 .774 0 1.729v20.542C0 23.227.792 24 1.771 24h20.451C23.2 24 24 23.227 24 22.271V1.729C24 .774 23.2 0 22.222 0h.003z"/></svg>
            </a>
          </div>
        </div>
        <div class="footer-links">
          <div class="footer-col">
            <h4>产品服务</h4>
            <RouterLink to="/services?tab=enterprise">跨境直邮</RouterLink>
            <RouterLink to="/services?tab=enterprise">国际快递</RouterLink>
            <RouterLink to="/services?tab=enterprise">仓配一体</RouterLink>
            <RouterLink to="/services?tab=enterprise">前置云仓</RouterLink>
            <RouterLink to="/services?tab=enterprise">港到港干线</RouterLink>
            <RouterLink to="/services?tab=personal">个人寄件</RouterLink>
          </div>
          <div class="footer-col">
            <h4>解决方案</h4>
            <RouterLink to="/solutions?tab=ai">AI机器人出海</RouterLink>
            <RouterLink to="/solutions?tab=trade">传统外贸出海</RouterLink>
            <RouterLink to="/solutions?tab=furniture">家具运输</RouterLink>
            <RouterLink to="/solutions?tab=ecom">跨境电商</RouterLink>
          </div>
          <div class="footer-col">
            <h4>服务支持</h4>
            <a href="http://www.yisujiyun.com/user.php" target="_blank">集运下单</a>
            <a href="http://www.geswl.com:8086/user/login" target="_blank">企业下单系统</a>
            <RouterLink to="/support?tab=track">运单查询</RouterLink>
            <RouterLink to="/support?tab=faq">常见问题</RouterLink>
            <RouterLink to="/support?tab=personal">寄件指南</RouterLink>
          </div>
          <div class="footer-col">
            <h4>关于我们</h4>
            <RouterLink to="/about?tab=intro">公司简介</RouterLink>
            <RouterLink to="/about?tab=history">发展历程</RouterLink>
            <RouterLink to="/about?tab=news">公司动态</RouterLink>
            <RouterLink to="/about?tab=contact">联系我们</RouterLink>
            <RouterLink to="/about?tab=jobs">招贤纳士</RouterLink>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <p>© {{ year }} 翼速国际物流有限公司 版权所有</p>
        <div class="footer-bottom-links">
          <a href="#">法律声明</a>
          <a href="#">隐私政策</a>
          <a href="#">Cookie设置</a>
          <a href="#">网站地图</a>
        </div>
        <p>沪ICP备XXXXXXXX号 | 沪公网安备XXXXXXXXXXXXXXXX号</p>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
const year = new Date().getFullYear()
</script>

<style scoped>
.footer {
  background: #0F172A;
  color: rgba(255,255,255,.75);
  padding: 60px 0 0;
}
.container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
}
.footer-main {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 60px;
  padding-bottom: 40px;
  border-bottom: 1px solid rgba(255,255,255,.08);
}
.footer-brand .logo {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
}
.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.logo-cn {
  font-size: 1.05rem;
  font-weight: 800;
  color: white;
  letter-spacing: 0.05em;
}
.logo-en {
  font-size: 0.6rem;
  font-family: 'Inter', sans-serif;
  color: #94A3B8;
  letter-spacing: 0.12em;
  font-weight: 600;
  text-transform: uppercase;
}
.footer-slogan {
  margin: 16px 0 12px;
  color: rgba(255,255,255,.6);
  font-size: 0.9rem;
}
.footer-contact p {
  margin: 4px 0;
  font-size: 0.85rem;
  color: rgba(255,255,255,.5);
}
.social-links {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}
.social-link {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: rgba(255,255,255,.08);
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255,255,255,.6);
  transition: all 0.25s;
}
.social-link:hover {
  background: rgba(255,255,255,.15);
  color: white;
}
.footer-links {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
}
.footer-col h4 {
  font-size: 0.9rem;
  font-weight: 700;
  color: white;
  margin-bottom: 16px;
}
.footer-col a, .footer-col :deep(a) {
  display: block;
  color: rgba(255,255,255,.55);
  font-size: 0.85rem;
  padding: 5px 0;
  text-decoration: none;
  transition: color 0.25s;
}
.footer-col a:hover, .footer-col :deep(a:hover) {
  color: #0EA5E9;
}
.footer-bottom {
  padding: 24px 0;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.footer-bottom p {
  margin: 0;
  font-size: 0.8rem;
  color: rgba(255,255,255,.35);
}
.footer-bottom-links {
  display: flex;
  gap: 20px;
  justify-content: center;
}
.footer-bottom-links a {
  color: rgba(255,255,255,.45);
  font-size: 0.8rem;
  text-decoration: none;
  transition: color 0.25s;
}
.footer-bottom-links a:hover {
  color: rgba(255,255,255,.7);
}

@media (max-width: 900px) {
  .footer-main {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  .footer-links {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 480px) {
  .footer-links {
    grid-template-columns: 1fr;
  }
  .footer-bottom-links {
    flex-wrap: wrap;
    gap: 12px;
  }
}
</style>
