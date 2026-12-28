<!-- SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at> -->
<!-- SPDX-License-Identifier: Apache-2.0 -->

<script setup lang="ts">
import { mount, type Mounted } from "pele";
import { onBeforeUnmount, onMounted, useTemplateRef, watch } from "vue";

const props = defineProps<{ source: string }>();
const container = useTemplateRef<HTMLDivElement>("container");
let diagram: Mounted | undefined;

onMounted(() => {
  diagram = mount(container.value!, decodeURIComponent(props.source));
});

watch(
  () => props.source,
  (source) => diagram?.update(decodeURIComponent(source))
);

onBeforeUnmount(() => diagram?.destroy());
</script>

<template>
  <div ref="container" class="pele-diagram"></div>
</template>

<style scoped>
.pele-diagram {
  --pele-bg: var(--vp-c-bg);
  --pele-fg: var(--vp-c-text-1);
  --pele-muted: var(--vp-c-text-2);
  --pele-line: var(--vp-c-text-2);
  --pele-surface: var(--vp-c-bg-soft);
  --pele-surface-alt: var(--vp-c-bg-alt);
  --pele-border: var(--vp-c-border);
  --pele-accent: var(--vp-c-brand-1);
  --pele-critical: var(--vp-c-danger-1);
  --pele-error: var(--vp-c-danger-1);
  --pele-font: var(--vp-font-family-base);
  --pele-font-mono: var(--vp-font-family-mono);
  margin: 1rem 0;
}

.pele-diagram :deep(.pele-cluster > rect) {
  fill: transparent;
}

.pele-diagram :deep(.pele-note > :is(rect, path)) {
  fill: color-mix(in srgb, #ffd208 25%, var(--vp-c-bg));
  stroke: #d9a900;
}
</style>
