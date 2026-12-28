<script setup lang="ts">
import { computed } from 'vue'
import { Line } from 'vue-chartjs'
import { Chart as ChartJS, CategoryScale, LinearScale, PointElement, LineElement, Tooltip, Filler } from 'chart.js'
import type { Point } from '../types/models'
import { dateTime } from '../utils/date'
ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, Tooltip, Filler)
const props = defineProps<{ points: Point[] }>()
const data = computed(() => ({
  labels: props.points.map(p => dateTime(p.atTime)),
  datasets: [{ label: 'Response time (ms)', data: props.points.map(p => p.avgResponseMs),
    borderColor: '#397c82', backgroundColor: '#e3f1f0', fill: true, tension: 0.2, pointRadius: 2 }]
}))
const options = { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true } } }
</script>

<template><div class="chart"><Line :data="data" :options="options" /></div></template>
