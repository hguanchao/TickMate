<template>
  <component :is="getMenuIcon(name)"/>
</template>

<script setup lang="ts">
import {getMenuIcon} from '@/utils/icons'

defineProps<{ name?: string }>()
</script>
