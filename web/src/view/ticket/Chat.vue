<template>
  <div class="chat-page">
    <!-- 左侧：会话列表 -->
    <div class="chat-side">
      <el-button type="primary" class="new-session-btn" @click="newSession" :disabled="streaming">
        <template #icon>
          <el-icon>
            <i-lucide-circle-plus/>
          </el-icon>
        </template>
        新会话
      </el-button>
      <el-scrollbar class="session-scroll">
        <div
            v-for="session in sessions"
            :key="session.sessionNo"
            class="session-item"
            :class="{active: session.sessionNo === currentSessionNo}"
            @click="loadSession(session.sessionNo)"
        >
          <el-icon>
            <i-lucide-message-square/>
          </el-icon>
          <span class="session-title">{{ session.title || '新会话' }}</span>
        </div>
        <el-empty v-if="!sessions.length" description="暂无会话" :image-size="60"/>
      </el-scrollbar>
    </div>

    <!-- 右侧：消息区 -->
    <div class="chat-main">
      <el-scrollbar ref="msgScrollRef" class="msg-scroll">
        <div class="msg-list">
          <el-empty v-if="!messages.length" description="向我描述出行计划，我来帮你查票、比价、下单">
            <template #image>
              <el-icon :size="56" color="var(--el-color-primary)">
                <i-lucide-sparkles/>
              </el-icon>
            </template>
          </el-empty>

          <template v-for="(msg, index) in messages" :key="index">
            <!-- 用户消息 -->
            <div v-if="msg.role === 'USER'" class="msg-row user">
              <div class="bubble user-bubble">{{ msg.content }}</div>
              <div class="avatar user-avatar">
                <el-icon>
                  <i-lucide-circle-user/>
                </el-icon>
              </div>
            </div>

            <!-- AI 消息 -->
            <div v-else class="msg-row ai">
              <div class="avatar ai-avatar">
                <el-icon>
                  <i-lucide-sparkles/>
                </el-icon>
              </div>
              <div class="bubble ai-bubble">
                <div class="msg-content">{{ msg.content || (msg.pending ? '思考中…' : '') }}</div>
                <!-- 政策引用来源 -->
                <el-collapse v-if="msg.citations?.length" class="citation-collapse">
                  <el-collapse-item :title="`引用来源（${msg.citations.length}）`">
                    <div v-for="(cite, ci) in msg.citations" :key="ci" class="citation-item">
                      <el-tag size="small" type="success">{{ cite.docTitle }}</el-tag>
                      <div class="citation-snippet">{{ cite.snippet }}</div>
                    </div>
                  </el-collapse-item>
                </el-collapse>
                <!-- 订单预览卡（HITL 确认流） -->
                <div v-if="msg.preview" class="preview-card">
                  <div class="preview-head">
                    <el-icon color="var(--el-color-primary)">
                      <i-lucide-clipboard-list/>
                    </el-icon>
                    <span>订单预览 · {{ msg.preview.scenicName }}</span>
                    <el-tag size="small" type="warning" v-if="!msg.previewConfirmed">待确认</el-tag>
                    <el-tag size="small" type="success" v-else>已确认</el-tag>
                  </div>
                  <el-descriptions :column="2" size="small" border>
                    <el-descriptions-item label="游玩日期">{{ msg.preview.visitDate }}</el-descriptions-item>
                    <el-descriptions-item label="时段">{{ msg.preview.timeSlot || '全天' }}</el-descriptions-item>
                  </el-descriptions>
                  <el-table :data="msg.preview.items" size="small" border class="preview-table">
                    <el-table-column label="票种" prop="ticketName"/>
                    <el-table-column label="单价" width="90" align="right">
                      <template #default="scope">¥{{ scope.row.unitPrice }}</template>
                    </el-table-column>
                    <el-table-column label="数量" prop="quantity" width="70" align="center"/>
                    <el-table-column label="小计" width="100" align="right">
                      <template #default="scope">¥{{ scope.row.subtotal }}</template>
                    </el-table-column>
                  </el-table>
                  <div class="preview-footer">
                    <span class="preview-total">
                      合计：<strong>¥{{ msg.preview.totalAmount }}</strong>
                    </span>
                    <span class="preview-expire" v-if="msg.preview.expireTime">
                      预览单有效期至 {{ formatTime(msg.preview.expireTime) }}
                    </span>
                  </div>
                  <div class="preview-refund" v-if="msg.preview.refundSummary">退改：{{ msg.preview.refundSummary }}</div>
                  <div class="preview-actions" v-if="!msg.previewConfirmed">
                    <el-button type="primary" size="small" @click="openConfirm(msg)">
                      确认下单（需 {{ msg.preview.requiredVisitorCount }} 位游客信息）
                    </el-button>
                  </div>
                </div>
                <!-- 订单结果卡 -->
                <div v-if="msg.order" class="order-card">
                  <div class="preview-head">
                    <el-icon>
                      <i-lucide-credit-card/>
                    </el-icon>
                    <span>订单 {{ msg.order.orderNo }}</span>
                    <el-tag size="small" :type="orderStatusMeta(msg.order.status).type as any">
                      {{ orderStatusMeta(msg.order.status).label }}
                    </el-tag>
                  </div>
                  <el-descriptions :column="2" size="small" border>
                    <el-descriptions-item label="景区">{{ msg.order.scenicName }}</el-descriptions-item>
                    <el-descriptions-item label="金额">¥{{ msg.order.totalAmount }}</el-descriptions-item>
                    <el-descriptions-item label="游玩日期">{{ msg.order.visitDate }}</el-descriptions-item>
                    <el-descriptions-item label="时段">{{ msg.order.timeSlot || '全天' }}</el-descriptions-item>
                  </el-descriptions>
                  <div class="preview-actions" v-if="msg.order.status === 'PENDING_PAYMENT'">
                    <el-button type="warning" size="small" @click="mockPay(msg)">模拟支付</el-button>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </div>
      </el-scrollbar>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
            v-model="input"
            type="textarea"
            :autosize="{minRows: 2, maxRows: 5}"
            placeholder="例如：帮我查一下黄山 2026-01-10 的门票，两个大人一个小孩"
            @keydown.enter.exact.prevent="send"
            :disabled="streaming"
        />
        <div class="input-actions">
          <span class="input-hint">Enter 发送 · Shift+Enter 换行</span>
          <el-button v-if="streaming" type="danger" plain @click="stopStream">停止</el-button>
          <el-button v-else type="primary" @click="send" :disabled="!input.trim()">发送</el-button>
        </div>
      </div>
    </div>

    <!-- 游客信息确认弹窗 -->
    <VisitorConfirmDialog
        ref="visitorDialogRef"
        v-model:visible="confirmVisible"
        :submitting="confirming"
        :required-count="requiredCount"
        :form="visitorForm"
        @cancel="confirmVisible = false"
        @confirm="submitConfirm"
    />
  </div>
</template>

<script setup lang="ts">
import {orderStatusMeta} from '@/api/tickmate'
import {useChat} from '@/composables/useChat'
import VisitorConfirmDialog from '@/components/ticket/VisitorConfirmDialog.vue'

const {
  sessions,
  currentSessionNo,
  messages,
  input,
  streaming,
  msgScrollRef,
  confirmVisible,
  confirming,
  requiredCount,
  visitorForm,
  formatTime,
  loadSession,
  newSession,
  send,
  stopStream,
  openConfirm,
  submitConfirm: submitChatConfirm,
  mockPay
} = useChat()

const visitorDialogRef = ref<InstanceType<typeof VisitorConfirmDialog>>()

const submitConfirm = async () => {
  if (visitorDialogRef.value?.formRef) {
    const valid = await visitorDialogRef.value.formRef.validate().then(() => true).catch(() => false)
    if (!valid) return
  }
  await submitChatConfirm()
}
</script>

<style scoped>
.chat-page {
  display: flex;
  gap: 12px;
  height: calc(100vh - 130px);
  min-height: 480px;
}

.chat-side {
  width: 230px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: var(--tk-border);
  border-radius: var(--tk-radius-md);
  padding: 10px;
}

.new-session-btn {
  width: 100%;
}

.session-scroll {
  flex: 1;
  margin-top: 10px;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border-radius: var(--tk-radius-sm);
  cursor: pointer;
  color: #475569;
  font-size: 13px;
}

.session-item:hover {
  background: var(--tk-bg-subtle);
}

.session-item.active {
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}

.session-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: var(--tk-border);
  border-radius: var(--tk-radius-md);
  overflow: hidden;
}

.msg-scroll {
  flex: 1;
}

.msg-list {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.msg-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.msg-row.user {
  flex-direction: row-reverse;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 20px;
}

.user-avatar {
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}

.ai-avatar {
  background: linear-gradient(135deg, #6366f1, #2563eb);
  color: #fff;
}

.bubble {
  max-width: 78%;
  padding: 10px 14px;
  border-radius: var(--tk-radius-md);
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.user-bubble {
  background: var(--el-color-primary);
  color: #fff;
  border-top-right-radius: 4px;
}

.ai-bubble {
  background: var(--tk-bg-page);
  border: var(--tk-border);
  border-top-left-radius: 4px;
}

.msg-content {
  min-height: 20px;
}

.citation-collapse {
  margin-top: 8px;
  border: none;
}

.citation-collapse :deep(.el-collapse-item__header) {
  font-size: 12px;
  color: var(--el-color-primary);
  height: 30px;
}

.citation-item {
  margin-bottom: 8px;
}

.citation-snippet {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
  white-space: normal;
}

.preview-card,
.order-card {
  margin-top: 10px;
  border: 1px solid var(--el-color-primary-light-7);
  border-radius: var(--tk-radius-sm);
  padding: 10px 12px;
  background: #fff;
  white-space: normal;
}

.preview-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 8px;
}

.preview-table {
  margin-top: 8px;
}

.preview-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  font-size: 13px;
}

.preview-total strong {
  color: #ef4444;
  font-size: 16px;
}

.preview-expire {
  color: #94a3b8;
  font-size: 12px;
}

.preview-refund {
  margin-top: 6px;
  font-size: 12px;
  color: #64748b;
}

.preview-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.input-area {
  border-top: var(--tk-border);
  padding: 12px 16px;
  background: #fff;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.input-hint {
  font-size: 12px;
  color: #94a3b8;
}

.visitor-alert {
  margin-bottom: 14px;
}
</style>
