<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  Archive,
  Award,
  BookOpen,
  Brain,
  CalendarCheck,
  CheckCheck,
  CircleCheck,
  Copy,
  Crown,
  Dumbbell,
  Earth,
  Eye,
  FileText,
  Flag,
  Flame,
  FlameKindling,
  Flower,
  Footprints,
  Gem,
  Glasses,
  Globe,
  GraduationCap,
  Hourglass,
  Infinity,
  Layers,
  LayoutGrid,
  Leaf,
  Library,
  Lightbulb,
  Lock,
  Medal,
  NotebookPen,
  Palette,
  PawPrint,
  Pencil,
  Repeat,
  Rocket,
  ScrollText,
  ShieldCheck,
  Sparkles,
  Star,
  Sun,
  Target,
  Telescope,
  TrendingUp,
  Trophy,
  Zap,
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
  gem: Gem,
  flag: Flag,
  'trending-up': TrendingUp,
  globe: Globe,
  flame: Flame,
  'flame-kindling': FlameKindling,
  dumbbell: Dumbbell,
  infinity: Infinity,
  'calendar-check': CalendarCheck,
  sun: Sun,
  crown: Crown,
  pencil: Pencil,
  library: Library,
  archive: Archive,
  'notebook-pen': NotebookPen,
  'file-text': FileText,
  'book-open': BookOpen,
  glasses: Glasses,
  'scroll-text': ScrollText,
  'graduation-cap': GraduationCap,
  telescope: Telescope,
  earth: Earth,
  layers: Layers,
  sparkles: Sparkles,
  eye: Eye,
  copy: Copy,
  'shield-check': ShieldCheck,
  brain: Brain,
  hourglass: Hourglass,
  'paw-print': PawPrint,
  repeat: Repeat,
  award: Award,
  'circle-check': CircleCheck,
  target: Target,
  zap: Zap,
  lightbulb: Lightbulb,
  star: Star,
  flower: Flower,
  leaf: Leaf,
  'layout-grid': LayoutGrid,
  palette: Palette,
}

const TIER_LABEL = { bronze: 'Bronze', silver: 'Silver', gold: 'Gold', platinum: 'Platinum' } as const
const TIER_COLOR = { bronze: '#b4743c', silver: '#8e99a6', gold: '#d4a017', platinum: '#6f7fe0' } as const
/** Badges grouped by how hard they are, hardest first. */
const tiers = computed(() =>
  (['platinum', 'gold', 'silver', 'bronze'] as const).map((tier) => {
    const badges = stats.value?.badges.filter((b) => b.tier === tier) ?? []
    return { tier, badges, earned: badges.filter((b) => b.earned).length }
  }),
)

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
            {{ stats.xp.toLocaleString('en-US') }} XP · {{ stats.level.nextAt - stats.xp }} XP to level {{ stats.level.level + 1 }} ·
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
      <div v-for="g in tiers" :key="g.tier" class="mb-4">
        <h3 class="mb-1.5 flex items-center gap-2 text-xs font-semibold">
          <span class="size-2.5 rounded-full" :style="{ background: TIER_COLOR[g.tier] }" />
          {{ TIER_LABEL[g.tier] }}
          <span class="muted font-normal">{{ g.earned }} of {{ g.badges.length }}</span>
        </h3>
        <ul class="grid grid-cols-3 gap-2 sm:grid-cols-5">
          <li
            v-for="b in g.badges"
            :key="b.id"
            class="flex flex-col items-center gap-1 rounded-lg p-2 text-center"
            :class="b.earned ? 'bg-violet-50 dark:bg-violet-950/40' : 'opacity-75'"
            :title="`${TIER_LABEL[b.tier]}: ${b.title}. ${b.description}${b.earned ? '' : ` (${b.value.toLocaleString('en-US')} / ${b.target.toLocaleString('en-US')})`}`"
          >
            <span
              class="flex size-10 items-center justify-center rounded-full border-[3px]"
              :class="b.earned ? 'text-white' : 'bg-slate-200 text-slate-400 dark:bg-slate-800'"
              :style="b.earned ? { background: TIER_COLOR[b.tier], borderColor: TIER_COLOR[b.tier] } : { borderColor: 'transparent' }"
            >
              <component :is="b.earned ? (ICONS[b.icon] ?? Award) : Lock" class="size-4" />
            </span>
            <span class="text-xs font-medium leading-tight">{{ b.title }}</span>
            <span v-if="b.earned" class="text-[10px] font-bold tracking-wider" :style="{ color: TIER_COLOR[b.tier] }">{{ TIER_LABEL[b.tier].toUpperCase() }}</span>
            <template v-else>
              <span class="h-1 w-3/4 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                <span class="block h-full" :style="{ width: `${Math.round(b.progress * 100)}%`, background: TIER_COLOR[b.tier] }" />
              </span>
              <span class="muted text-[10px] tabular-nums">{{ b.value.toLocaleString('en-US') }} / {{ b.target.toLocaleString('en-US') }}</span>
            </template>
          </li>
        </ul>
      </div>
      <p class="muted mt-3 text-center text-xs">
        XP: 20 per topic you complete, 15 per note, 10 per review passed, 5 per flashcard stage, 5 per note read to the end.
      </p>
    </div>
  </section>
</template>
