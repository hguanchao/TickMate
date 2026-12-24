import type {Page} from '@/model'
import {get, post} from '@/utils/request'
import {authStore} from '@/store/system'

// ==================== 会话与对话（SSE） ====================

export interface ChatSession {
    id: string
    sessionNo: string
    title: string
    createTime: string
}

export interface ChatMessage {
    id?: string
    sessionNo: string
    role: 'USER' | 'ASSISTANT' | 'SYSTEM' | 'TOOL'
    content: string
    citations?: string
    traceJson?: string
    createTime?: string
}

export interface PolicyCitation {
    docId: string
    docTitle: string
    snippet: string
    score?: number
}

export interface OrderPreviewItem {
    ticketTypeId: string
    ticketName: string
    unitPrice: number
    quantity: number
    subtotal: number
}

export interface OrderPreviewVO {
    previewId: string
    scenicId: string
    scenicName: string
    visitDate: string
    timeSlot: string
    items: OrderPreviewItem[]
    totalAmount: number
    refundSummary: string
    requiredVisitorCount: number
    idempotentKey: string
    expireTime: string
}

/** SSE card 事件载荷：预览单卡片 */
export interface StreamCard {
    type: 'PREVIEW_ORDER'
    data: OrderPreviewVO
}

export interface VisitorInput {
    name: string
    idCardType: 'ID_CARD'
    idCardNo: string
}

export interface ConfirmOrderDTO {
    previewId: string
    idempotentKey: string
    visitors: VisitorInput[]
}

export const ChatApi = {
    sessions: () => get<ChatSession[]>('/chat/sessions'),
    messages: (sessionNo: string) => get<ChatMessage[]>(`/chat/sessions/${sessionNo}/messages`),

    /**
     * SSE 流式对话。后端 POST /chat/stream 返回 text/event-stream，
     * 事件序列：begin → chunk* → card? → done；异常发 error。
     */
    stream(body: { sessionNo?: string; content: string }, handlers: {
        onBegin?: (sessionNo: string) => void
        onChunk?: (text: string) => void
        onCard?: (card: StreamCard) => void
        onDone?: (messageNo?: string) => void
        onError?: (message: string) => void
    }): { abort: () => void } {
        const controller = new AbortController()
        const auth = authStore().authInfo
        const headers: Record<string, string> = {
            'Content-Type': 'application/json'
        }
        if (auth?.accessToken) {
            headers[auth.tokenHeader || 'Authorization'] = `${auth.tokenPrefix || 'Bearer'} ${auth.accessToken}`
        }
        fetch('/chat/stream', {
            method: 'POST',
            headers,
            signal: controller.signal,
            body: JSON.stringify(body)
        }).then(async response => {
            if (!response.ok || !response.body) {
                handlers.onError?.(`请求失败（HTTP ${response.status}）`)
                return
            }
            const reader = response.body.getReader()
            const decoder = new TextDecoder('utf-8')
            let buffer = ''
            while (true) {
                const {done, value} = await reader.read()
                if (done) break
                buffer += decoder.decode(value, {stream: true})
                // SSE 消息以空行分隔；每条消息由 event: xxx 与 data: xxx 行组成
                const blocks = buffer.split('\n\n')
                buffer = blocks.pop() || ''
                for (const block of blocks) {
                    let event = 'message'
                    const dataLines: string[] = []
                    for (const line of block.split('\n')) {
                        if (line.startsWith('event:')) {
                            event = line.slice(6).trim()
                        } else if (line.startsWith('data:')) {
                            dataLines.push(line.slice(5).trim())
                        }
                    }
                    if (!dataLines.length) continue
                    let payload: any = null
                    const raw = dataLines.join('\n')
                    try {
                        payload = JSON.parse(raw)
                    } catch {
                        payload = raw
                    }
                    switch (event) {
                        case 'begin':
                            handlers.onBegin?.(typeof payload === 'string' ? payload : payload?.sessionNo)
                            break
                        case 'chunk':
                            handlers.onChunk?.(typeof payload === 'string' ? payload : payload?.text ?? '')
                            break
                        case 'card':
                            handlers.onCard?.(payload as StreamCard)
                            break
                        case 'done':
                            handlers.onDone?.(payload?.messageNo)
                            break
                        case 'error':
                            handlers.onError?.(typeof payload === 'string' ? payload : payload?.message || '对话异常')
                            break
                    }
                }
            }
        }).catch((error: any) => {
            if (error?.name === 'AbortError') return
            handlers.onError?.(error?.message || '网络异常')
        })
        return {abort: () => controller.abort()}
    }
}

// ==================== 订单 ====================

export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'USED' | 'CANCELLED' | 'REFUNDED' | 'TIMEOUT'

export interface OrderItemVO {
    ticketName: string
    unitPrice: number
    quantity: number
    subtotal: number
}

export interface OrderVO {
    orderNo: string
    scenicName: string
    visitDate: string
    timeSlot: string
    totalAmount: number
    status: OrderStatus
    channel: string
    payTime?: string
    createTime: string
    items?: OrderItemVO[]
    visitors?: string
}

export const OrderStatusOptions = [
    {value: 'PENDING_PAYMENT', label: '待支付', type: 'warning'},
    {value: 'PAID', label: '已支付', type: 'success'},
    {value: 'USED', label: '已核销', type: 'primary'},
    {value: 'CANCELLED', label: '已取消', type: 'info'},
    {value: 'REFUNDED', label: '已退款', type: 'info'},
    {value: 'TIMEOUT', label: '已超时', type: 'danger'}
] as const

export const orderStatusMeta = (status?: OrderStatus) =>
    OrderStatusOptions.find(item => item.value === status) || {label: status || '-', type: 'info'}

export class Order {
    /** 订单分页（后端入参为 page/size，与 system 域 current/size 不同） */
    public static async pageList(query: { page: number; size: number; status?: string }) {
        return post<Page<OrderVO[]>>('/api/order/pageList', {...query})
    }

    public static detail(orderNo: string) {
        return get<OrderVO>(`/api/order/${orderNo}`)
    }

    public static confirm(data: ConfirmOrderDTO) {
        return post<OrderVO>('/api/order/confirm', data)
    }

    public static mockPay(orderNo: string, payType?: string) {
        const params = new URLSearchParams({orderNo})
        if (payType) params.set('payType', payType)
        return post<OrderVO>(`/api/order/mockPay?${params.toString()}`)
    }

    public static refund(orderNo: string, action: 'CANCEL' | 'REFUND', reason?: string) {
        const params = new URLSearchParams({action})
        if (reason) params.set('reason', reason)
        return post<RefundResultVO>(`/api/order/${orderNo}/refund?${params.toString()}`)
    }
}

export interface RefundResultVO {
    orderNo: string
    action: string
    success: boolean
    message?: string
    order?: OrderVO
}

// ==================== 放票订阅 ====================

export interface ReleaseSubscriptionVO {
    id: string
    scenicId: string
    scenicName: string
    visitDate: string
    timeSlot: string
    channel: string
    status: 'ACTIVE' | 'TRIGGERED' | 'CANCELLED'
    lastCheckTime?: string
    remainQty?: number
    createTime: string
}

export interface SubscribeDTO {
    scenicId: string
    visitDate: string
    timeSlot?: string
}

export class Subscription {
    public static my() {
        return get<ReleaseSubscriptionVO[]>('/api/subscription/my')
    }

    /** 后端为 @RequestParam 形式，参数走 query string */
    public static subscribe(data: SubscribeDTO & { channel?: string }) {
        const params = new URLSearchParams({
            scenicId: String(data.scenicId),
            visitDate: data.visitDate
        })
        if (data.timeSlot) params.set('timeSlot', data.timeSlot)
        if (data.channel) params.set('channel', data.channel)
        return post<ReleaseSubscriptionVO>(`/api/subscription/subscribe?${params.toString()}`)
    }

    public static cancel(id: string) {
        return post<ReleaseSubscriptionVO>(`/api/subscription/${id}/cancel`)
    }
}

// ==================== 政策知识库 ====================

export interface PolicyDocVO {
    id: string
    title: string
    content: string
    version: number
    status: string
    chunkCount?: number
    createTime?: string
    updateTime?: string
}

export interface PolicyDocUpsertDTO {
    id?: string
    title: string
    content: string
}

/** upsert 返回的分片结果（后端 PolicyDocManageService.MapResult） */
export interface PolicyUpsertResult {
    docId?: number
    version?: number
    sections?: number
}

export class Policy {
    public static docs() {
        return get<PolicyDocVO[]>('/api/policy/docs')
    }

    public static upsert(data: PolicyDocUpsertDTO) {
        return post<PolicyUpsertResult>('/api/policy/docs', data)
    }

    public static rebuild() {
        return post<number>('/rag/rebuild')
    }
}

// ==================== 评测 ====================

export interface EvalCaseResult {
    caseNo: string
    question: string
    expectKeywords: string[]
    answer: string
    keywordPassed: boolean
    citationPassed: boolean
    citationTotal: number
    citationHit: number
}

export interface EvalRunVO {
    runNo: string
    total: number
    passed: number
    answerRate: number
    citationTotal: number
    citationHit: number
    citationRate: number
    promptTokens: number
    completionTokens: number
    cost: number
    durationMs: number
    model: string
    status: 'RUNNING' | 'DONE' | 'FAILED'
    error?: string
    createTime: string
    results?: EvalCaseResult[]
}

export class Eval {
    public static run() {
        return post<EvalRunVO>('/api/eval/run')
    }

    public static async runs(page = 1, size = 10) {
        const params = new URLSearchParams({page: String(page), size: String(size)})
        return get<Page<EvalRunVO[]>>(`/api/eval/runs?${params.toString()}`)
    }

    public static detail(runNo: string) {
        return get<EvalRunVO>(`/api/eval/run/${runNo}`)
    }

    public static exportUrl(runNo: string) {
        return `/api/eval/run/${runNo}/export`
    }
}

// ==================== 景区（订阅表单用） ====================

export interface ScenicAreaVO {
    id: string
    name: string
    city?: string
}

export const ScenicApi = {
    areas: () => get<ScenicAreaVO[]>('/api/scenic/areas')
}
