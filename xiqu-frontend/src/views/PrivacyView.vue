<template>
  <div class="legal-page">
    <div class="legal-card">
      <h1 class="legal-title">隐私政策</h1>
      <p class="legal-updated">更新日期：2026年10月15日 · 生效日期：2026年10月15日</p>

      <section>
        <h2>一、我们收集的信息</h2>
        <p>为向您提供戏曲文化交流服务，我们会收集以下信息：</p>
        <ul>
          <li><strong>账号信息</strong>：注册时填写的用户名、邮箱、密码（加密存储）、昵称、头像；</li>
          <li><strong>兴趣偏好</strong>：您主动选择的剧种兴趣标签；</li>
          <li><strong>内容信息</strong>：您发布的帖子、评论、收藏记录；</li>
          <li><strong>使用信息</strong>：剧目浏览记录、推荐反馈、AI 问答记录（用于改进服务质量）；</li>
          <li><strong>日志信息</strong>：IP 地址、访问时间（用于安全防护与限流，不用于其他用途）。</li>
        </ul>
      </section>

      <section>
        <h2>二、信息的使用</h2>
        <p>我们仅将收集的信息用于以下目的：</p>
        <ul>
          <li>提供账号注册、登录、身份验证服务；</li>
          <li>根据您的兴趣偏好提供个性化剧目推荐；</li>
          <li>提供 AI 戏曲知识问答服务；</li>
          <li>保障平台安全（限流、防滥用）；</li>
          <li>改进与优化平台服务质量。</li>
        </ul>
        <p>我们不会将您的个人信息用于与上述目的无关的用途。</p>
      </section>

      <section>
        <h2>三、信息的共享与披露</h2>
        <p>我们承诺不会出售您的个人信息。仅在以下情形共享必要信息：</p>
        <ul>
          <li><strong>AI 服务提供商</strong>：您使用 AI 问答时，您输入的问题文本会发送至 DeepSeek 大模型服务以生成回答。请避免在提问中包含个人敏感信息；</li>
          <li><strong>法律法规要求</strong>：根据法律法规、司法机关或行政机关的强制要求；</li>
          <li><strong>保护合法权益</strong>：为保护用户、公众或本平台的合法权益所必需。</li>
        </ul>
      </section>

      <section>
        <h2>四、信息的存储与保护</h2>
        <ul>
          <li>密码采用 BCrypt 强哈希加密存储，任何人（包括平台管理员）均无法查看明文密码；</li>
          <li>登录凭证（Token）设置有效期，过期需重新登录；</li>
          <li>数据库访问仅限授权服务器，接口具备限流与安全防护；</li>
          <li>您的信息存储于中华人民共和国境内的服务器。</li>
        </ul>
      </section>

      <section>
        <h2>五、您的权利</h2>
        <ul>
          <li><strong>查询与更正</strong>：您可在个人中心查看并修改昵称、头像、兴趣标签等信息；</li>
          <li><strong>删除</strong>：您可删除自己发布的帖子与评论；</li>
          <li><strong>注销</strong>：如需注销账号并删除全部个人信息，请联系平台管理员处理；</li>
          <li><strong>撤回同意</strong>：停止使用本平台即视为撤回对信息收集的授权。</li>
        </ul>
      </section>

      <section>
        <h2>六、Cookie 与本地存储</h2>
        <p>本平台使用浏览器 localStorage 保存登录 Token 与基础用户信息，仅用于身份验证，不追踪您的浏览行为，不用于广告推送。您可随时通过浏览器清除本地存储。</p>
      </section>

      <section>
        <h2>七、未成年人保护</h2>
        <p>本平台主要面向成年人提供服务。若您为未成年人，请在监护人陪同与同意下使用本平台服务，并避免发布个人真实信息。</p>
      </section>

      <section>
        <h2>八、政策更新</h2>
        <p>我们可能适时修订本政策。重大变更将通过平台公告通知您。您继续使用本平台服务即表示接受修订后的政策。</p>
      </section>

      <section>
        <h2>九、联系我们</h2>
        <p>如您对本隐私政策或个人信息保护有任何疑问、意见或投诉，可通过平台社区留言联系管理员，我们将在 15 个工作日内予以回复。</p>
      </section>

      <div class="legal-footer">
        <router-link to="/register" class="legal-link">← 返回注册</router-link>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'PrivacyView'
}
</script>

<style scoped>
.legal-page {
  min-height: 100vh;
  background: #F5F5F0;
  padding: 40px 20px;
}

.legal-card {
  max-width: 800px;
  margin: 0 auto;
  background: #fff;
  border-radius: 12px;
  padding: 48px 56px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.08);
}

.legal-title {
  font-size: 28px;
  color: #C62D2D;
  font-family: 'STKaiti', 'KaiTi', serif;
  text-align: center;
  margin: 0 0 8px;
  letter-spacing: 4px;
}

.legal-updated {
  text-align: center;
  color: #999;
  font-size: 13px;
  margin-bottom: 36px;
}

section {
  margin-bottom: 28px;
}

h2 {
  font-size: 18px;
  color: #333;
  border-left: 4px solid #C62D2D;
  padding-left: 12px;
  margin: 0 0 12px;
}

p, li {
  font-size: 14px;
  line-height: 1.9;
  color: #555;
}

ul {
  padding-left: 22px;
}

.legal-footer {
  text-align: center;
  margin-top: 36px;
  padding-top: 24px;
  border-top: 1px solid #eee;
}

.legal-link {
  color: #C62D2D;
  text-decoration: none;
  font-size: 14px;
}

.legal-link:hover {
  text-decoration: underline;
}

@media (max-width: 640px) {
  .legal-card {
    padding: 28px 20px;
  }
}
</style>
