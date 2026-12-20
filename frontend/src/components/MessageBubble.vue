<template>
  <div class="message-wrapper" :class="message.role">
    <div class="message-bubble" :class="[message.role, { streaming: isStreaming && message.role === 'assistant' }]">
      <ToolCallCard v-for="(tool, idx) in message.toolCalls" :key="idx" :tool="tool" />
      <div v-if="message.content" class="markdown-body" v-html="rendered"></div>
      <span v-if="isStreaming && message.role === 'assistant' && !message.content && message.toolCalls.length === 0" class="typing-indicator">
        <span class="typing-dot"></span>
        <span class="typing-dot"></span>
        <span class="typing-dot"></span>
      </span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.min.css'
import ToolCallCard from './ToolCallCard.vue'

marked.setOptions({
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) return hljs.highlight(code, { language: lang }).value
    return hljs.highlightAuto(code).value
  },
  breaks: true
})

const props = defineProps({ message: { type: Object, required: true }, isStreaming: { type: Boolean, default: false } })
const rendered = computed(() => props.message.content ? marked.parse(props.message.content) : '')
</script>

<style scoped>
.message-wrapper { display: flex; animation: fadeSlideUp 0.3s ease-out both; max-width: 85%; }
.message-wrapper.user { align-self: flex-end; }
.message-wrapper.assistant { align-self: flex-start; }
.message-bubble {
  padding: 14px 20px; border-radius: 18px; line-height: 1.68;
  font-size: 14px; overflow-wrap: break-word; position: relative;
}
.message-bubble.user {
  background: var(--bubble-user-bg); color: var(--bubble-user-text);
  border-bottom-right-radius: 6px;
}
.message-bubble.assistant {
  background: var(--bubble-assistant-bg); color: var(--bubble-assistant-text);
  border-bottom-left-radius: 6px; box-shadow: var(--shadow-sm);
  border: 1px solid var(--border-color);
}
.message-bubble.streaming { border-color: var(--accent); box-shadow: 0 0 0 2px var(--accent-glow); }

.markdown-body :deep(p) { margin: 4px 0; }
.markdown-body :deep(pre) {
  background: #1a1a2e; color: #e2e8f0;
  padding: 16px; border-radius: 12px; overflow-x: auto;
  margin: 12px 0; font-size: 13px; font-family: var(--font-mono); line-height: 1.6;
}
.markdown-body :deep(code) {
  background: rgba(0,0,0,0.06); padding: 2px 6px; border-radius: 5px;
  font-size: 13px; font-family: var(--font-mono);
}
[data-theme="dark"] .markdown-body :deep(code) { background: rgba(255,255,255,0.08); }
.markdown-body :deep(pre code) { background: none; padding: 0; font-size: inherit; }
.markdown-body :deep(ul), .markdown-body :deep(ol) { padding-left: 24px; margin: 8px 0; }
.markdown-body :deep(li) { margin: 3px 0; }
.markdown-body :deep(blockquote) { border-left: 3px solid var(--accent); padding-left: 16px; color: var(--text-secondary); margin: 10px 0; font-style: italic; }
.markdown-body :deep(h2) { font-size: 18px; margin: 16px 0 8px; font-weight: 700; }
.markdown-body :deep(h3) { font-size: 15px; margin: 12px 0 6px; font-weight: 600; }
.markdown-body :deep(table) { border-collapse: collapse; margin: 10px 0; width: 100%; font-size: 13px; }
.markdown-body :deep(th) { background: var(--bg-secondary); padding: 8px 12px; text-align: left; font-weight: 600; border-bottom: 2px solid var(--border-color); }
.markdown-body :deep(td) { padding: 8px 12px; border-bottom: 1px solid var(--border-color); }
.markdown-body :deep(strong) { font-weight: 700; }

.typing-indicator { display: inline-flex; gap: 5px; padding: 6px 2px; }
.typing-dot {
  width: 7px; height: 7px; border-radius: 50%;
  background: var(--text-tertiary);
  animation: typingBounce 1.4s infinite ease-in-out both;
}
.typing-dot:nth-child(1) { animation-delay: -0.32s; }
.typing-dot:nth-child(2) { animation-delay: -0.16s; }

@keyframes fadeSlideUp { from { opacity: 0; transform: translateY(12px); } to { opacity: 1; transform: translateY(0); } }
@keyframes typingBounce { 0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; } 40% { transform: scale(1); opacity: 1; } }

@media (max-width: 700px) {
  .message-wrapper { max-width: 92%; }
  .message-bubble { padding: 11px 14px; border-radius: 16px; }
  .markdown-body :deep(pre) { padding: 12px; border-radius: 10px; font-size: 12px; }
  .markdown-body :deep(table) { display: block; overflow-x: auto; white-space: nowrap; }
}
</style>
