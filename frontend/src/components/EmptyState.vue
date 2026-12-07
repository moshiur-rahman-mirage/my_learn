<script setup lang="ts">
import type { Component } from 'vue'

defineProps<{ icon: Component; title: string; text?: string }>()
</script>

<template>
  <div class="card flex flex-col items-center px-6 py-12 text-center">
    <span class="mb-4 grid size-16 place-items-center rounded-2xl bg-emerald-50 ring-1 ring-emerald-100 dark:bg-emerald-500/10 dark:ring-emerald-500/20">
      <component :is="icon" class="size-8 text-emerald-600 dark:text-emerald-400" />
    </span>
    <h3 class="text-base font-semibold">{{ title }}</h3>
    <p v-if="text" class="muted mt-1 max-w-md text-sm">{{ text }}</p>
    <div class="mt-4 flex flex-wrap justify-center gap-2"><slot /></div>
  </div>
</template>
