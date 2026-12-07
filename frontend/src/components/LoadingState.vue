<script setup lang="ts">
import { LoaderCircle } from 'lucide-vue-next'

defineProps<{ text?: string }>()
</script>

<template>
  <div class="py-10" role="status" aria-live="polite">
    <div class="muted flex items-center justify-center gap-2 text-sm">
      <LoaderCircle class="size-5 animate-spin" /> {{ text ?? 'Loading…' }}
    </div>
    <div class="mx-auto mt-6 max-w-xl space-y-3" aria-hidden="true">
      <div class="skeleton h-5 w-2/5" />
      <div class="skeleton h-4 w-full" />
      <div class="skeleton h-4 w-5/6" />
      <div class="skeleton h-4 w-3/5" />
    </div>
  </div>
</template>
