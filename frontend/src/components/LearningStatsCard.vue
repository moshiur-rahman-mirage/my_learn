<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  Award,
  BookOpen,
  Brain,
  CheckCheck,
  Flame,
  FlameKindling,
  Footprints,
  Glasses,
  Layers,
  Library,
  Lock,
  Medal,
  Pencil,
  Rocket,
  Target,
  Trophy,
} from 'lucide-vue-next'
import type { Component } from 'vue'
import { useLearningStats } from '../composables/useLearningStats'

/** Level, XP, today's goal and badges (the same numbers as the phone's Home and Profile). */
const { stats, goal, setGoal } = useLearningStats()

const ICONS: Record<string, Component> = {
  footsteps: Footprints,
  'check-check': CheckCheck,
  rocket: Rocket,
  medal: Medal,
  trophy: Trophy,
  flame: Flame,
  'flame-kindling': FlameKindling,
  pencil: Pencil,
  library: Library,
  'book-open': BookOpen,
  glasses: Glasses,
  layers: Layers,
  brain: Brain,
  award: Award,
}

const editingGoal = ref(false)
const goalInput = ref(goal.value)
function saveGoal() {
  setGoal(Math.round(Number(goalInput.value)))
  editingGoal.value = false
}

const earned = computed(() => stats.value?.badges.filter((b) => b.earned).length ?? 0)
const goalPct = computed(() => (stats.value ? Math.min(100, Math.round((stats.value.actionsToday / stats.value.goal) * 100)) : 0))
const levelPct = computed(() => (stats.value ? Math.round((stats.value.level.into / stats.value.level.span) * 100) : 0))
</script>

<template>
  <section v-if="stats" class="card space-y-5 p-4">
    <div class="grid gap-5 md:grid-cols-2">
      <!-- level -->
      <div class="flex items-center gap-4">
        <div class="flex size-16 shrink-0 items-center justify-center rounded-full bg-violet-600 text-2xl font-bold text-white">
          {{ stats.level.level }}
        </div>
        <div class="min-w-0 flex-1 space-y-1.5">
          <p class="muted text-xs font-semibold tracking-wide">LEVEL {{ stats.level.level }}</p>
          <p class="text-lg font-semibold">{{ stats.level.title }}</p>
          <div class="h-1.5 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
            <div class="h-full bg-violet-600 transition-all" :style="{ width: `${levelPct}%` }" />
          </div>
          <p class="muted text-xs tabular-nums">
            {{ stats.xp.toLocaleString() }} XP · {{ stats.level.nextAt - stats.xp }} XP to level {{ stats.level.level + 1 }} ·
            {{ earned }}/{{ stats.badges.length }} badges
          </p>
        </div>
      </div>

      <!-- today's goal -->
      <div class="flex items-center gap-4">
        <div class="flex size-16 shrink-0 items-center justify-center rounded-full" :class="goalPct >= 100 ? 'bg-emerald-600 text-white' : 'bg-slate-100 dark:bg-slate-800'">
          <Target class="size-7" />
        </div>
        <div class="min-w-0 flex-1 space-y-1.5">
          <p class="muted text-xs font-semibold tracking-wide">TODAY'S GOAL</p>
          <p class="text-lg font-semibold tabular-nums">
            {{ stats.actionsToday }} / {{ stats.goal }}
            <span class="muted text-sm font-normal">learning actions</span>
          </p>
          <div class="h-1.5 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
            <div class="h-full transition-all" :class="goalPct >= 100 ? 'bg-emerald-600' : 'bg-sky-600'" :style="{ width: `${goalPct}%` }" />
          </div>
          <p class="muted flex items-center gap-2 text-xs">
            A topic ticked, a card or topic reviewed, or a note read on the phone.
            <button v-if="!editingGoal" class="underline hover:no-underline" @click="(goalInput = goal), (editingGoal = true)">Change goal</button>
            <span v-else class="flex items-center gap-1">
              <input v-model.number="goalInput" type="number" min="1" max="500" class="input h-6 w-16 px-1 py-0 text-xs" aria-label="Daily goal" @keydown.enter="saveGoal" />
              <button class="underline" @click="saveGoal">Save</button>
            </span>
          </p>
        </div>
      </div>
    </div>

    <!-- badges -->
    <div>
      <h2 class="mb-2 text-sm font-semibold">Badges</h2>
      <ul class="grid grid-cols-3 gap-2 sm:grid-cols-5">
        <li
          v-for="b in stats.badges"
          :key="b.id"
          class="flex flex-col items-center gap-1 rounded-lg p-2 text-center"
          :class="b.earned ? 'bg-violet-50 dark:bg-violet-950/40' : 'opacity-70'"
          :title="`${b.title}: ${b.description}${b.earned ? '' : ` (${Math.round(b.progress * 100)}%)`}`"
        >
          <span class="flex size-9 items-center justify-center rounded-full" :class="b.earned ? 'bg-violet-600 text-white' : 'bg-slate-200 text-slate-400 dark:bg-slate-800'">
            <component :is="b.earned ? (ICONS[b.icon] ?? Award) : Lock" class="size-4" />
          </span>
          <span class="text-xs font-medium leading-tight">{{ b.title }}</span>
          <span v-if="!b.earned" class="h-1 w-3/4 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
            <span class="block h-full bg-violet-600" :style="{ width: `${Math.round(b.progress * 100)}%` }" />
          </span>
        </li>
      </ul>
      <p class="muted mt-3 text-center text-xs">
        XP: 20 per topic you complete, 15 per note, 10 per review passed, 5 per flashcard stage, 5 per note read to the end.
      </p>
    </div>
  </section>
</template>
