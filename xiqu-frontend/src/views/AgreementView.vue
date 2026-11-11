<template>
  <div class="legal-page">
    <div class="legal-card">
      <h1 class="legal-title">用户服务协议</h1>
      <p class="legal-updated">更新日期：2026年10月15日 · 生效日期：2026年10月15日</p>

      <section>
        <h2>一、协议确认与接受</h2>
        <p>欢迎使用戏曲文化交流平台（以下简称"本平台"）。您在注册账号、使用本平台服务前，请仔细阅读本协议全部内容。您点击"同意"或实际使用本平台服务，即视为您已充分理解并接受本协议的全部条款。</p>
      </section>

      <section>
        <h2>二、服务内容</h2>
        <p>本平台为用户提供以下服务：</p>
        <ul>
          <li>戏曲剧目信息浏览、检索与个性化推荐；</li>
          <li>AI 戏曲知识问答服务（由第三方大模型提供支持）；</li>
          <li>社区发帖、评论、收藏等互动交流功能；</li>
          <li>用户兴趣管理与个人中心服务。</li>
        </ul>
        <p>本平台有权根据运营需要对服务内容进行调整，并通过页面公告等方式通知用户。</p>
      </section>

      <section>
        <h2>三、账号注册与使用</h2>
        <ul>
          <li>您承诺提供真实、准确的注册信息，并及时更新；</li>
          <li>您应妥善保管账号与密码，因您主动泄露导致的损失由您自行承担；</li>
          <li>禁止出售、出借、转让账号；</li>
          <li>发现账号被盗用应立即通知本平台。</li>
        </ul>
      </section>

      <section>
        <h2>四、用户行为规范</h2>
        <p>您在使用本平台时不得发布或传播以下内容：</p>
        <ul>
          <li>违反国家法律法规、危害国家安全、泄露国家秘密的内容；</li>
          <li>色情、赌博、暴力、恐怖、教唆犯罪的内容；</li>
          <li>侮辱、诽谤他人，侵害他人名誉权、隐私权等合法权益的内容；</li>
          <li>虚假信息、诈骗信息、垃圾广告及恶意营销内容；</li>
          <li>侵犯他人知识产权的内容；</li>
          <li>其他违反法律法规、公序良俗的内容。</li>
        </ul>
        <p>对违反上述规范的内容，本平台有权不经通知直接删除、屏蔽，并对账号采取警告、禁言、封禁等措施；情节严重的将依法移交有关部门。</p>
      </section>

      <section>
        <h2>五、知识产权</h2>
        <p>本平台所包含的剧目资料、界面设计、程序代码等知识产权归本平台或相应权利人所有。用户在平台发布的原创内容，其著作权归用户所有，但用户授予本平台在全球范围内、免费的、非独占的使用许可，用于平台运营与推广。</p>
      </section>

      <section>
        <h2>六、AI 服务特别说明</h2>
        <p>本平台 AI 问答内容由人工智能模型生成，仅供学习参考，不构成任何专业建议。AI 生成内容可能存在不准确之处，请您自行甄别。请勿向 AI 提交个人敏感信息或他人隐私信息。</p>
      </section>

      <section>
        <h2>七、免责声明</h2>
        <ul>
          <li>因不可抗力、网络故障、第三方原因导致的服务中断，本平台不承担责任；</li>
          <li>用户因违反本协议给第三方造成损失的，由用户自行承担责任；</li>
          <li>本平台对用户发布内容的真实性、合法性不承担保证责任。</li>
        </ul>
      </section>

      <section>
        <h2>八、协议变更与终止</h2>
        <p>本平台有权根据法律法规及运营需要修改本协议，修改后的协议一经公布即生效。若您不同意修改后的协议，请停止使用本平台服务。本平台有权对严重违规用户终止提供服务。</p>
      </section>

      <section>
        <h2>九、法律适用与争议解决</h2>
        <p>本协议的订立、执行与解释均适用中华人民共和国法律。因本协议产生的争议，双方应友好协商解决；协商不成的，任何一方可向本平台运营方所在地人民法院提起诉讼。</p>
      </section>

      <div class="legal-footer">
        <router-link to="/register" class="legal-link">← 返回注册</router-link>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'AgreementView'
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
