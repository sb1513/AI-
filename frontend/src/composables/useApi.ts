import type { GenerateRequest, GenerationProgress, Meta, ScriptPackage, ComparisonReport, ClueCard, GameCharacter, TimelineEvent, CharacterScript, HostManual, Ending } from '../types'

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

  /** 获取 JSON 导出 URL */
  function getJsonUrl(id: string): string {
    return `${BASE}/export/${id}`
  }

  /** 重新生成某个模块 */
  async function regenerateModule(id: string, module: string, req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/regenerate?module=${module}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(req || {})
    })
    if (!resp.ok) throw new Error(`重新生成失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新线索卡列表 */
  async function updateClues(id: string, clues: ClueCard[], req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/clues`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ clues, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新线索失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新角色列表 */
  async function updateCharacters(id: string, characters: GameCharacter[], req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/characters`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ characters, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新角色失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新时间线 */
  async function updateTimeline(id: string, timeline: TimelineEvent[], req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/timeline`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ timeline, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新时间线失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新角色个人剧本 */
  async function updateScripts(id: string, scripts: Record<string, CharacterScript>, req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/scripts`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ scripts, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新个人剧本失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新结局分支 */
  async function updateEndings(id: string, endings: Ending[], req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/endings`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ endings, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新结局失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新主持人手册 */
  async function updateHostManual(id: string, manual: HostManual, req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/manual`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ manual, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新主持人手册失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 更新真相文本 */
  async function updateTruth(id: string, truth: string, req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/truth`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ truth, request: req || null })
    })
    if (!resp.ok) throw new Error(`更新真相失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** AI 定向修改某个模块 */
  async function aiEditModule(id: string, module: string, instruction: string, req?: GenerateRequest): Promise<ScriptPackage | null> {
    const resp = await fetch(`${BASE}/scripts/${id}/ai-edit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ module, instruction, request: req || null })
    })
    if (!resp.ok) throw new Error(`AI修改失败: HTTP ${resp.status}`)
    return resp.json()
  }

  /** 停止进行中的生成（可指定 taskId 停止特定任务） */
  async function stopGeneration(taskId?: string): Promise<boolean> {
    const url = taskId
      ? `${BASE}/generate/stop?taskId=${encodeURIComponent(taskId)}`
      : `${BASE}/generate/stop`
    const resp = await fetch(url, { method: 'POST' })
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

  return { generate, generateStream, getPackage, listScripts, deleteScript, getPdfUrl, getJsonUrl,
           stopGeneration, regenerateModule, updateClues,
           updateCharacters, updateTimeline, updateScripts, updateEndings, updateHostManual, updateTruth,
           aiEditModule,
           saveComparison, listComparisons, getComparison, deleteComparison }
}