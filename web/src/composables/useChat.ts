import {nextTick, onBeforeUnmount, onMounted, ref} from 'vue'
import {ElMessage} from 'element-plus'
import {
  ChatApi,
  Order,
  type ChatMessage,
  type ChatSession,
  type OrderPreviewVO,
  type OrderVO,
  type PolicyCitation,
  type StreamCard,
  type VisitorInput
} from '@/api/tickmate'

export interface LocalMessage {
  role: 'USER' | 'ASSISTANT'
  content: string
  pending?: boolean
  citations?: PolicyCitation[]
  preview?: OrderPreviewVO
  previewConfirmed?: boolean
  order?: OrderVO
}

/**
 * 对话页面流程：
 * 加载会话 -> 发送消息并订阅 SSE -> 展示预览卡 -> 用户确认下单 -> 模拟支付。
 */
export function useChat() {
  const sessions = ref<ChatSession[]>([])
  const currentSessionNo = ref('')
  const messages = ref<LocalMessage[]>([])
  const input = ref('')
  const streaming = ref(false)
  const msgScrollRef = ref()

  let aborter: { abort: () => void } | null = null

  const confirmVisible = ref(false)
  const confirming = ref(false)
  const requiredCount = ref(1)
  let confirmTarget: LocalMessage | null = null
  const visitorForm = ref<{ visitors: VisitorInput[] }>({visitors: []})
  const formatTime = (value?: string) =>
    value ? value.replace('T', ' ').slice(0, 19) : ''

  const scrollToBottom = () => {
    nextTick(() => msgScrollRef.value?.setScrollPercentage?.(100))
  }

  const loadSessions = async () => {
    try {
      const response = await ChatApi.sessions()
      sessions.value = response.data || []
    } catch {
      sessions.value = []
    }
  }

  const loadSession = async (sessionNo: string) => {
    if (streaming.value) return
    currentSessionNo.value = sessionNo
    messages.value = []
    try {
      const response = await ChatApi.messages(sessionNo)
      const history: ChatMessage[] = response.data || []
      for (const item of history) {
        const local: LocalMessage = {
          role: item.role as 'USER' | 'ASSISTANT',
          content: item.content
        }
        if (item.role === 'ASSISTANT' && item.citations) {
          try {
            const parsed = JSON.parse(item.citations)
            if (Array.isArray(parsed)) local.citations = parsed
          } catch {
            // citations 非法 JSON 时忽略
          }
        }
        messages.value.push(local)
      }
      scrollToBottom()
    } catch {
      ElMessage.error('会话消息加载失败')
    }
  }

  const newSession = () => {
    currentSessionNo.value = ''
    messages.value = []
  }

  const send = () => {
    const content = input.value.trim()
    if (!content || streaming.value) return
    input.value = ''
    messages.value.push({role: 'USER', content})
    const assistant: LocalMessage = {
      role: 'ASSISTANT',
      content: '',
      pending: true
    }
    messages.value.push(assistant)
    streaming.value = true
    scrollToBottom()

    aborter = ChatApi.stream(
      {sessionNo: currentSessionNo.value || undefined, content},
      {
        onBegin: (sessionNo) => {
          if (sessionNo && !currentSessionNo.value) {
            currentSessionNo.value = sessionNo
          }
        },
        onChunk: (text) => {
          assistant.pending = false
          assistant.content += text
          scrollToBottom()
        },
        onCard: (card: StreamCard) => {
          if (card.type === 'PREVIEW_ORDER') {
            assistant.preview = card.data
            scrollToBottom()
          }
        },
        onDone: () => {
          assistant.pending = false
          streaming.value = false
          aborter = null
          loadSessions()
          scrollToBottom()
        },
        onError: (message) => {
          assistant.pending = false
          assistant.content = assistant.content || `（对话异常：${message}）`
          streaming.value = false
          aborter = null
          ElMessage.error(message)
        }
      }
    )
  }

  const stopStream = () => {
    aborter?.abort()
    aborter = null
    streaming.value = false
  }

  const openConfirm = (message: LocalMessage) => {
    if (!message.preview) return
    confirmTarget = message
    requiredCount.value = message.preview.requiredVisitorCount || 1
    visitorForm.value = {
      visitors: Array.from({length: requiredCount.value}, () => ({
        name: '',
        idCardType: 'ID_CARD' as const,
        idCardNo: ''
      }))
    }
    confirmVisible.value = true
  }

  const submitConfirm = async () => {
    if (!confirmTarget?.preview) return

    confirming.value = true
    try {
      const response = await Order.confirm({
        previewId: confirmTarget.preview.previewId,
        idempotentKey: confirmTarget.preview.idempotentKey,
        visitors: visitorForm.value.visitors
      })
      confirmTarget.previewConfirmed = true
      confirmTarget.order = response.data
      confirmVisible.value = false
      ElMessage.success('下单成功，请完成支付')
      scrollToBottom()
    } finally {
      confirming.value = false
    }
  }

  const mockPay = async (message: LocalMessage) => {
    if (!message.order) return
    try {
      const response = await Order.mockPay(message.order.orderNo)
      message.order = response.data
      ElMessage.success('支付成功')
    } catch {
      // 请求拦截器统一提示
    }
  }

  onMounted(loadSessions)
  onBeforeUnmount(() => aborter?.abort())

  return {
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
    loadSessions,
    loadSession,
    newSession,
    send,
    stopStream,
    openConfirm,
    submitConfirm,
    mockPay
  }
}
