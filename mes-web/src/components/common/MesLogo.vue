<template>
  <svg
    :class="['mes-logo-svg', { 'mes-logo-mini': mini }]"
    viewBox="0 0 64 64"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
  >
    <defs>
      <linearGradient :id="`${prefix}Bg`" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" :stop-color="bgStart" />
        <stop offset="1" :stop-color="bgEnd" />
      </linearGradient>
      <linearGradient :id="`${prefix}Steel`" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" :stop-color="steelStart" />
        <stop offset="1" :stop-color="steelEnd" />
      </linearGradient>
      <linearGradient :id="`${prefix}Amber`" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#fbbf24" />
        <stop offset="1" stop-color="#f59e0b" />
      </linearGradient>
    </defs>
    <path
      d="M32 3 L57 17 L57 47 L32 61 L7 47 L7 17 Z"
      :fill="`url(#${prefix}Bg)`"
      :stroke="mini ? steelEnd : `url(#${prefix}Steel)`"
      stroke-width="1.6"
    />
    <g transform="translate(32 32)">
      <g :fill="mini ? steelStart : `url(#${prefix}Steel)`">
        <rect x="-2" y="-15" width="4" height="5" rx="0.6" />
        <rect x="-2" y="10" width="4" height="5" rx="0.6" />
        <rect x="-15" y="-2" width="5" height="4" rx="0.6" />
        <rect x="10" y="-2" width="5" height="4" rx="0.6" />
        <template v-if="!mini">
          <rect transform="rotate(45)" x="-2" y="-15" width="4" height="5" rx="0.6" />
          <rect transform="rotate(45)" x="-2" y="10" width="4" height="5" rx="0.6" />
          <rect transform="rotate(45)" x="-15" y="-2" width="5" height="4" rx="0.6" />
          <rect transform="rotate(45)" x="10" y="-2" width="5" height="4" rx="0.6" />
        </template>
      </g>
      <circle r="10" :fill="circleFill" :stroke="`url(#${prefix}Amber)`" stroke-width="1.6" />
      <path
        d="M-6 4 V-4 L-3 1 L0 -4 V4"
        :stroke="`url(#${prefix}Amber)`"
        stroke-width="2"
        fill="none"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
    </g>
  </svg>
</template>

<script setup lang="ts">
withDefaults(defineProps<{
  prefix?: string
  mini?: boolean
  bgStart?: string
  bgEnd?: string
  steelStart?: string
  steelEnd?: string
  circleFill?: string
}>(), {
  prefix: 'logo',
  mini: false,
  bgStart: '#3b82f6',
  bgEnd: '#1d4ed8',
  steelStart: '#dbeafe',
  steelEnd: '#93c5fd',
  circleFill: '#1e3a8a',
})
</script>

<style scoped>
.mes-logo-svg { width: 32px; height: 32px; flex-shrink: 0; filter: drop-shadow(0 2px 4px rgba(59, 130, 246, 0.3)); }
.mes-logo-mini { width: 28px; height: 28px; }
</style>