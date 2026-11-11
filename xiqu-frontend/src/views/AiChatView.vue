<template>
  <div class="ai-chat-page">
    <!-- 聊天主区域 -->
    <div class="chat-container">
      <!-- 装饰边框 -->
      <div class="chat-frame">
        <div class="frame-corner top-left"></div>
        <div class="frame-corner top-right"></div>
        <div class="frame-corner bottom-left"></div>
        <div class="frame-corner bottom-right"></div>
        
        <!-- 欢迎语区域 -->
        <div v-if="messages.length === 0" class="welcome-section">
          <div class="welcome-icon">🎭</div>
          <h2 class="welcome-title">梨园雅韵，AI 相伴</h2>
          <p class="welcome-subtitle">请问您想了解什么戏曲知识？</p>
          <p class="welcome-hint">支持连续追问；涉及本站剧目时，回答会标注引用的剧目资料，点击即可查看原文</p>
          
          <!-- 推荐问题 -->
          <div class="recommended-questions">
            <p class="questions-label">您可以问我：</p>
            <div class="question-tags">
              <el-tag 
                v-for="(q, index) in recommendedQuestions" 
                :key="index"
                class="question-tag"
                @click="fillQuestion(q)"
              >
                {{ q }}
              </el-tag>
            </div>
          </div>
        </div>

        <!-- 聊天消息区域 -->
        <div class="messages-area" ref="messagesAreaRef">
          <div 
            v-for="(msg, index) in messages" 
            :key="index"
            class="message-item"
            :class="msg.role"
          >
            <!-- AI 头像 -->
            <div v-if="msg.role === 'assistant'" class="message-avatar ai-avatar">
              <span class="avatar-icon">🤖</span>
            </div>
            
            <!-- 消息气泡 -->
            <div class="message-bubble">
              <div class="message-content">{{ msg.content }}</div>
              <!-- 引用来源（RAG 检索命中的剧目资料） -->
              <div v-if="msg.role === 'assistant' && msg.sources && msg.sources.length" class="message-sources">
                <span class="sources-label">参考资料</span>
                <router-link
                  v-for="src in msg.sources"
                  :key="src.index"
                  :to="`/opera/${src.operaId}`"
                  class="source-chip"
                  :title="`查看《${src.operaName}》详情`"
                >[{{ src.index }}]《{{ src.operaName }}》· {{ src.section }}</router-link>
              </div>
              <div class="message-time">{{ msg.time }}</div>
            </div>
            
            <!-- 用户头像 -->
            <div v-if="msg.role === 'user'" class="message-avatar user-avatar">
              <span class="avatar-icon">{{ username?.charAt(0) || '游' }}</span>
            </div>
          </div>

          <!-- 加载状态 -->
          <div v-if="isLoading" class="message-item assistant">
            <div class="message-avatar ai-avatar">
              <span class="avatar-icon">🤖</span>
            </div>
            <div class="message-bubble loading-bubble">
              <div class="loading-dots">
                <span class="dot"></span>
                <span class="dot"></span>
                <span class="dot"></span>
              </div>
              <span class="loading-text">AI 正在思考...</span>
            </div>
          </div>
        </div>

        <!-- 输入区域 -->
        <div class="input-area">
          <div class="input-wrapper">
            <el-input
              v-model="userInput"
              type="textarea"
              :rows="2"
              placeholder="请输入您想了解的戏曲知识..."
              resize="none"
              @keydown.enter.exact.prevent="sendMessage"
              class="chat-input"
            />
            <el-button 
              type="primary" 
              class="send-btn"
              @click="sendMessage"
              :disabled="!userInput.trim() || isLoading"
            >
              <span class="send-icon">➤</span>
              发送
            </el-button>
          </div>
          <div class="input-tips">
            <span>按 Enter 发送，Shift + Enter 换行</span>
            <el-button text class="clear-btn" @click="clearChat">
              <el-icon><Delete /></el-icon> 清空对话
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { Delete } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

// 响应式数据
const userInput = ref('')
const messages = ref([])
const isLoading = ref(false)
const messagesAreaRef = ref(null)

// 推荐问题
const recommendedQuestions = [
  '《霸王别姬》中虞姬为什么自刎？',
  '杜丽娘是怎么死而复生的？',
  '有哪些女扮男装的戏？',
  '空城计里诸葛亮是怎么退敌的？',
  '京剧四大名旦是谁？'
]

// 多轮对话：最多携带的历史消息条数（与后端保持一致）
const MAX_HISTORY = 6

// 用户名
const username = ref('用户')

onMounted(() => {
  const userInfo = localStorage.getItem('userInfo')
  if (userInfo) {
    try {
      username.value = JSON.parse(userInfo).username || '用户'
    } catch (e) {
      username.value = '用户'
    }
  }
})

// 填入推荐问题
const fillQuestion = (question) => {
  userInput.value = question
  sendMessage()
}

// 发送消息（SSE 流式输出，打字机效果）
const sendMessage = async () => {
  const content = userInput.value.trim()
  if (!content || isLoading.value) return

  // 多轮对话：取本次提问之前的有效消息作为历史（跳过发送失败的提问）
  const history = messages.value
    .filter(m => !m.failed && m.content && m.content.trim())
    .slice(-MAX_HISTORY)
    .map(m => ({ role: m.role, content: m.content }))

  // 添加用户消息
  const userMsg = {
    role: 'user',
    content,
    time: formatTime(new Date())
  }
  messages.value.push(userMsg)

  userInput.value = ''
  await scrollToBottom()

  isLoading.value = true
  let started = false

  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/ai/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: JSON.stringify({ message: content, history })
    })

    // 未登录 / 登录过期：引导重新登录
    if (response.status === 401) {
      isLoading.value = false
      userMsg.failed = true
      ElMessage.warning('登录已过期，请重新登录后再使用 AI 问答')
      router.push({ path: '/login', query: { redirect: '/ai-chat' } })
      return
    }
    // 触发限流 / 每日配额用完：展示后端返回的提示
    if (response.status === 429) {
      isLoading.value = false
      userMsg.failed = true
      let msg = '提问太频繁了，请稍后再试'
      try {
        const data = await response.json()
        if (data?.message) msg = data.message
      } catch (e) { /* 忽略解析失败，使用默认提示 */ }
      ElMessage.warning(msg)
      return
    }

    if (!response.ok || !response.body) {
      throw new Error('流式接口不可用')
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    // 后端会先推送一条 event: sources（引用来源），再推送回答正文
    let pendingSources = []

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const events = buffer.split('\n\n')
      buffer = events.pop() || ''

      for (const rawEvent of events) {
        // 按 SSE 规范解析：event 行给出事件名；同一事件的多行 data 用换行拼接（保留回答中的换行）
        let eventName = 'message'
        const dataLines = []
        for (const line of rawEvent.split('\n')) {
          if (line.startsWith('event:')) eventName = line.slice(6).trim()
          else if (line.startsWith('data:')) dataLines.push(line.slice(5))
        }
        if (!dataLines.length) continue
        const text = dataLines.join('\n')

        if (eventName === 'sources') {
          try { pendingSources = JSON.parse(text) || [] } catch (e) { pendingSources = [] }
          continue
        }
        if (!text) continue

        if (!started) {
          started = true
          isLoading.value = false
          messages.value.push({ role: 'assistant', content: '', sources: pendingSources, time: formatTime(new Date()) })
        }
        // 通过代理访问，确保响应式更新
        messages.value[messages.value.length - 1].content += text
        await scrollToBottom()
      }
    }

    if (!started) {
      isLoading.value = false
      userMsg.failed = true
      ElMessage.error('AI 暂时无法回答，请稍后再试')
    }
  } catch (error) {
    isLoading.value = false
    console.error('AI 流式请求失败:', error)
    if (started) {
      messages.value[messages.value.length - 1].content += '\n\n[服务中断，请重试]'
    } else {
      userMsg.failed = true
      ElMessage.error('AI 服务暂时不可用，请稍后再试')
    }
  } finally {
    isLoading.value = false
  }
}

// 格式化时间
const formatTime = (date) => {
  const hours = date.getHours().toString().padStart(2, '0')
  const minutes = date.getMinutes().toString().padStart(2, '0')
  return `${hours}:${minutes}`
}

// 滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (messagesAreaRef.value) {
    messagesAreaRef.value.scrollTop = messagesAreaRef.value.scrollHeight
  }
}

// 清空对话
const clearChat = () => {
  messages.value = []
  ElMessage.success('对话已清空，开始新的话题吧')
}
</script>

<style scoped>
/* CSS 变量 - 中国风配色 */
/* 颜色变量定义在页面根元素上（scoped 样式中的 :root 不会生效） */
.ai-chat-page {
  --chinese-red: #C62D2D;
  --chinese-red-light: #E8453C;
  --chinese-red-dark: #A52424;
  --chinese-gold: #D4AF37;
  --chinese-gold-light: #E5C76B;
  --chinese-black: #1A1A1A;
  --chinese-white: #F5F5F0;
  --chinese-cream: #FFF9E6;
  --chinese-blue: #2E5A88;
  --chinese-jade: #7CBAA5;
}

/* 页面布局 */
.ai-chat-page {
  min-height: 100vh;
  background: linear-gradient(135deg, var(--chinese-black) 0%, #2D2D2D 50%, var(--chinese-black) 100%);
  position: relative;
}

/* 聊天容器 */
.chat-container {
  padding: 24px 20px 40px;
  display: flex;
  justify-content: center;
  min-height: 100vh;
}

.chat-frame {
  width: 100%;
  max-width: 900px;
  height: calc(100vh - 140px);
  background: var(--chinese-white);
  border-radius: 16px;
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}

/* 装饰边框 */
.frame-corner {
  position: absolute;
  width: 60px;
  height: 60px;
  z-index: 10;
}

.frame-corner::before,
.frame-corner::after {
  content: '';
  position: absolute;
  background: var(--chinese-gold);
}

.top-left {
  top: 0;
  left: 0;
}
.top-left::before {
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
}
.top-left::after {
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
}

.top-right {
  top: 0;
  right: 0;
}
.top-right::before {
  top: 0;
  right: 0;
  width: 100%;
  height: 4px;
}
.top-right::after {
  top: 0;
  right: 0;
  width: 4px;
  height: 100%;
}

.bottom-left {
  bottom: 0;
  left: 0;
}
.bottom-left::before {
  bottom: 0;
  left: 0;
  width: 100%;
  height: 4px;
}
.bottom-left::after {
  bottom: 0;
  left: 0;
  width: 4px;
  height: 100%;
}

.bottom-right {
  bottom: 0;
  right: 0;
}
.bottom-right::before {
  bottom: 0;
  right: 0;
  width: 100%;
  height: 4px;
}
.bottom-right::after {
  bottom: 0;
  right: 0;
  width: 4px;
  height: 100%;
}

/* 欢迎区域 */
.welcome-section {
  text-align: center;
  padding: 60px 40px;
  background: linear-gradient(180deg, var(--chinese-cream) 0%, var(--chinese-white) 100%);
  border-bottom: 2px solid rgba(212, 175, 55, 0.3);
}

.welcome-icon {
  font-size: 80px;
  margin-bottom: 20px;
  animation: float 3s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

.welcome-title {
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 36px;
  color: var(--chinese-red);
  margin: 0 0 12px 0;
  letter-spacing: 8px;
}

.welcome-subtitle {
  font-size: 18px;
  color: #666;
  margin: 0 0 40px 0;
}

.recommended-questions {
  max-width: 500px;
  margin: 0 auto;
}

.questions-label {
  font-size: 14px;
  color: #999;
  margin-bottom: 16px;
}

.question-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: center;
}

.question-tag {
  padding: 10px 20px;
  font-size: 14px;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid var(--chinese-red);
  color: var(--chinese-red);
  background: transparent;
}

.question-tag:hover {
  background: var(--chinese-red);
  color: white;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(198, 45, 45, 0.3);
}

/* 消息区域 */
.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 20px 30px;
  background: linear-gradient(180deg, #FAFAFA 0%, var(--chinese-white) 100%);
  scroll-behavior: smooth;
}

.message-item {
  display: flex;
  align-items: flex-start;
  margin-bottom: 24px;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin: 0 12px;
}

.ai-avatar {
  background: linear-gradient(135deg, var(--chinese-blue) 0%, #1E3A5F 100%);
  box-shadow: 0 4px 12px rgba(46, 90, 136, 0.3);
}

.user-avatar {
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  box-shadow: 0 4px 12px rgba(198, 45, 45, 0.3);
}

.avatar-icon {
  font-size: 24px;
  color: white;
}

.message-bubble {
  max-width: 70%;
  padding: 16px 20px;
  border-radius: 16px;
  position: relative;
}

.user .message-bubble {
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-light) 100%);
  color: white;
  border-bottom-right-radius: 4px;
}

.assistant .message-bubble {
  background: #F5F5F5;
  color: #333;
  border-bottom-left-radius: 4px;
  border: 1px solid #E8E8E8;
}

.message-content {
  font-size: 15px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-sources {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #DDD;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.sources-label {
  font-size: 12px;
  color: #999;
  margin-right: 2px;
}

.source-chip {
  font-size: 12px;
  color: #A52424;
  background: #FFF4E6;
  border: 1px solid #F0D9B5;
  border-radius: 10px;
  padding: 2px 8px;
  text-decoration: none;
  transition: background 0.2s;
}

.source-chip:hover {
  background: #FDE7CC;
}

.welcome-hint {
  font-size: 13px;
  color: #999;
  margin: -28px 0 32px;
}

.message-time {
  font-size: 11px;
  margin-top: 8px;
  opacity: 0.7;
  text-align: right;
}

.user .message-time {
  color: rgba(255, 255, 255, 0.8);
}

.assistant .message-time {
  color: #999;
}

/* 加载状态 */
.loading-bubble {
  display: flex;
  align-items: center;
  gap: 12px;
}

.loading-dots {
  display: flex;
  gap: 4px;
}

.loading-dots .dot {
  width: 8px;
  height: 8px;
  background: var(--chinese-blue);
  border-radius: 50%;
  animation: bounce 1.4s ease-in-out infinite;
}

.loading-dots .dot:nth-child(1) { animation-delay: 0s; }
.loading-dots .dot:nth-child(2) { animation-delay: 0.2s; }
.loading-dots .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.5; }
  40% { transform: scale(1); opacity: 1; }
}

.loading-text {
  font-size: 14px;
  color: #666;
}

/* 输入区域 */
.input-area {
  padding: 20px 30px;
  background: var(--chinese-white);
  border-top: 2px solid rgba(212, 175, 55, 0.2);
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.chat-input {
  flex: 1;
}

.chat-input :deep(.el-textarea__inner) {
  border: 2px solid #E8E8E8;
  border-radius: 12px;
  padding: 12px 16px;
  font-size: 15px;
  line-height: 1.6;
  transition: all 0.3s ease;
  background: #FAFAFA;
}

.chat-input :deep(.el-textarea__inner:focus) {
  border-color: var(--chinese-red);
  box-shadow: 0 0 0 3px rgba(198, 45, 45, 0.1);
  background: white;
}

.send-btn {
  height: 44px;
  padding: 0 24px;
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  border: none;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.3s ease;
}

.send-btn:hover:not(:disabled) {
  background: linear-gradient(135deg, var(--chinese-red-light) 0%, var(--chinese-red) 100%);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(198, 45, 45, 0.4);
}

.send-btn:disabled {
  background: #CCC;
  cursor: not-allowed;
}

.send-icon {
  font-size: 18px;
}

.input-tips {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  font-size: 12px;
  color: #999;
}

.clear-btn {
  color: #999;
  font-size: 12px;
}

.clear-btn:hover {
  color: var(--chinese-red);
}

/* 滚动条样式 */
.messages-area::-webkit-scrollbar {
  width: 6px;
}

.messages-area::-webkit-scrollbar-track {
  background: #F1F1F1;
  border-radius: 3px;
}

.messages-area::-webkit-scrollbar-thumb {
  background: var(--chinese-gold);
  border-radius: 3px;
}

.messages-area::-webkit-scrollbar-thumb:hover {
  background: #C9A227;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .chat-container {
    padding: 16px 10px 20px;
  }

  .chat-frame {
    height: calc(100vh - 100px);
    border-radius: 12px;
  }

  .welcome-section {
    padding: 40px 20px;
  }

  .welcome-icon {
    font-size: 60px;
  }

  .welcome-title {
    font-size: 28px;
    letter-spacing: 4px;
  }

  .welcome-subtitle {
    font-size: 16px;
  }

  .messages-area {
    padding: 16px;
  }

  .message-bubble {
    max-width: 85%;
    padding: 12px 16px;
  }

  .message-avatar {
    width: 36px;
    height: 36px;
    margin: 0 8px;
  }

  .avatar-icon {
    font-size: 18px;
  }

  .input-area {
    padding: 16px;
  }

  .send-btn {
    padding: 0 16px;
    font-size: 14px;
  }

  .frame-corner {
    width: 40px;
    height: 40px;
  }
}
</style>
