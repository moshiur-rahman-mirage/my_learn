<script setup lang="ts">
import { computed } from 'vue'
import type { Progress } from '../types/api'
import { percentLabel } from '../lib/format'

const props = withDefaults(defineProps<{ progress: Progress; size?: 'sm' | 'md' | 'lg'; showLabel?: boolean }>(), {
  size: 'md',
  showLabel: true,
})

// a sliver stays visible for tiny non-zero progress so "started" reads differently from "not started"
const width = computed(() => {
  const p = props.progress.percent ?? 0
  return `${p > 0 ? Math.max(p, 2) : 0}%`
})
const height = computed(() => ({ sm: 'h-1.5', md: 'h-2', lg: 'h-3' })[props.size])
const done = computed(() => props.progress.percent === 100)
</script>

<template>
  <div class="flex items-center gap-2">
    <div
      class="flex-1 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800"
      :class="height"
      role="progressbar"
      :aria-valuenow="progress.percent ?? undefined"
      aria-valuemin="0"
      aria-valuemax="100"
      :aria-label="percentLabel(progress)"
    >
      <div
        class="h-full rounded-full bg-gradient-to-r transition-[width] duration-500 ease-out"
        :class="done ? 'from-emerald-500 to-teal-400' : 'from-emerald-600 to-emerald-400 dark:from-emerald-500 dark:to-emerald-300'"
        :style="{ width }"
      />
    </div>
    <span
      v-if="showLabel"
      class="w-12 shrink-0 text-right text-xs tabular-nums"
      :class="progress.percent === null ? 'muted' : 'font-medium'"
      >{{ percentLabel(progress) }}</span
    >
  </div>
</template>
