import type { GenerateRequest, GenerationProgress, Meta, ScriptPackage, ComparisonReport } from '../types'

const BASE = '/api'

export function useApi() {
  async function generate(req: GenerateRequest): Promise<ScriptPackage> {
    const resp = await fetch(`${BASE}/generate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(req)
    })
    if (!resp.ok) {
      throw new Error(`生成失败: HTTP ${resp.status}`)
    }
    return resp.json()
  }

  /**
   * 流式生成：通过 SSE 读取实时进度。
   * onProgress 每步调用一次；onDone 生成完成后调用。
   * 连接中断时自动 re-throw。
   */
  async function generateStream(
    req: GenerateRequest,
    onProgress: (p: GenerationProgress) => void,
    signal?: AbortSignal
  ): Promise<ScriptPackage> {
    const resp = await fetch(`${BASE}/generate/stream`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(req),
      signal
    })
    if (!resp.ok) throw new Error(`生成失败: HTTP ${resp.status}`)
    if (!resp.body) throw new Error('浏览器不支持流式响应')

    const reader = resp.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let finalPkg: ScriptPackage | null = null

    /** 处理一个完整的 SSE 事件块（以空行分隔），提取 data: 行并解析 JSON。 */
    const handleEvent = (rawEvent: string) => {
      const dataLines: string[] = []
      for (const line of rawEvent.split('\n')) {
        // Spring SseEmitter 输出的是 `data:{...}`（无空格），兼容 `data: {...}`
        if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trimStart())
        }
      }
      if (dataLines.length === 0) return
      const jsonStr = dataLines.join('\n')
      let event: GenerationProgress
      try {
        event = JSON.parse(jsonStr)
      } catch (e) {
        return // 跳过非 JSON 数据行
      }
      onProgress(event)
      if (event.type === 'done' && event.pkg) {
        finalPkg = event.pkg
      }
      if (event.type === 'error') {
        throw new Error(event.message || '生成失败')
      }
    }

    const consume = (chunk: string) => {
      buffer += chunk.replace(/\r\n/g, '\n')
      let sepIndex: number
      while ((sepIndex = buffer.indexOf('\n\n')) !== -1) {
        const rawEvent = buffer.slice(0, sepIndex)
        buffer = buffer.slice(sepIndex + 2)
        handleEvent(rawEvent)
      }
    }

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      consume(decoder.decode(value, { stream: true }))
    }
    // 冲刷解码器残余 + 最后一个未以空行结尾的事件
    consume(decoder.decode())
    if (buffer.trim()) handleEvent(buffer)

    if (!finalPkg) throw new Error('未收到完整剧本')
    return finalPkg
  }

  async function getPackage(id: string): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/export/${id}`)
    if (!resp.ok) return null
    return resp.json()
  }

  async function listScripts(): Promise<Meta[]> {
    const resp = await fetch(`${BASE}/scripts`)
    if (!resp.ok) return []
    return resp.json()
  }

  async function deleteScript(id: string): Promise<boolean> {
    const resp = await fetch(`${BASE}/scripts/${id}`, { method: 'DELETE' })
    if (!resp.ok) return false
    return resp.json()
  }

  function getPdfUrl(id: string): string {
    return `${BASE}/export/${id}/pdf`
  }

  /** 停止当前进行中的生成 */
  async function stopGeneration(): Promise<boolean> {
    const resp = await fetch(`${BASE}/generate/stop`, { method: 'POST' })
    if (!resp.ok) return false
    return resp.json()
  }

  // ── 对比实验报告 ──

  async function saveComparison(report: ComparisonReport): Promise<ComparisonReport> {
    const resp = await fetch(`${BASE}/comparisons`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(report)
    })
    if (!resp.ok) throw new Error(`保存报告失败: HTTP ${resp.status}`)
    return resp.json()
  }

  async function listComparisons(): Promise<ComparisonReport[]> {
    const resp = await fetch(`${BASE}/comparisons`)
    if (!resp.ok) return []
    return resp.json()
  }

  async function getComparison(id: string): Promise<ComparisonReport | null> {
    const resp = await fetch(`${BASE}/comparisons/${id}`)
    if (!resp.ok) return null
    return resp.json()
  }

  async function deleteComparison(id: string): Promise<boolean> {
    const resp = await fetch(`${BASE}/comparisons/${id}`, { method: 'DELETE' })
    if (!resp.ok) return false
    return resp.json()
  }

  return { generate, generateStream, getPackage, listScripts, deleteScript, getPdfUrl, stopGeneration,
           saveComparison, listComparisons, getComparison, deleteComparison }
}