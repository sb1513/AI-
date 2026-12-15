<template>
  <section>
    <h4 class="dsh-section-title">⚠️ 小模型逻辑检测结果</h4>
    <div class="dsh-card">
      <div v-for="(issue, i) in issues" :key="i" class="dsh-issue" :class="issueClass(issue.severity)">
        <strong>[{{ SEVERITY_LABELS[issue.severity] }}] [{{ ISSUE_TYPE_LABELS[issue.type] }}]</strong>
        <span>{{ issue.location }}</span>：
        <span>{{ issue.description }}</span>
        <br />
        <small class="issue-suggestion">建议：{{ issue.suggestion }}</small>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import {
  ISSUE_TYPE_LABELS,
  SEVERITY_LABELS,
  type LogicIssue,
  type Severity
} from '../types'

defineProps<{ issues: LogicIssue[] }>()

function issueClass(severity: Severity): string {
  if (severity === 'CRITICAL') return 'dsh-issue--critical'
  if (severity === 'WARNING') return 'dsh-issue--warning'
  return ''
}
</script>

<style scoped>
.issue-suggestion {
  color: var(--dsw-alias-state-done-primary);
}
</style>