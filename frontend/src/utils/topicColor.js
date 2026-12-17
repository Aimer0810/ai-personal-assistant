/**
 * 根据主题名称生成确定性颜色（基于字符串哈希）。
 * 返回 { bg, color } 用于主题标签和圆点。
 */
export function topicColor(topic) {
  const colors = [
    { bg: 'rgba(99,102,241,0.1)', color: '#6366f1' },
    { bg: 'rgba(16,185,129,0.1)', color: '#10b981' },
    { bg: 'rgba(245,158,11,0.1)', color: '#f59e0b' },
    { bg: 'rgba(239,68,68,0.1)', color: '#ef4444' },
    { bg: 'rgba(6,182,212,0.1)', color: '#06b6d4' },
    { bg: 'rgba(168,85,247,0.1)', color: '#a855f7' },
    { bg: 'rgba(236,72,153,0.1)', color: '#ec4899' },
    { bg: 'rgba(59,130,246,0.1)', color: '#3b82f6' },
  ]
  let h = 0
  for (let i = 0; i < topic.length; i++) h = ((h << 5) - h + topic.charCodeAt(i)) | 0
  return colors[Math.abs(h) % colors.length]
}

/**
 * 仅返回颜色值（用于圆点等单色场景）。
 */
export function topicColorValue(topic) {
  return topicColor(topic).color
}
