// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

// https://vitepress.dev/guide/custom-theme
import DefaultTheme from "vitepress/theme";
import type { Theme } from "vitepress";
import PeleDiagram from "vitepress-plugin-pele/PeleDiagram.vue";
import { enableZoom } from "vitepress-plugin-zoom";
import "./style.css";

export default {
  extends: DefaultTheme,
  enhanceApp({ app }) {
    app.component("PeleDiagram", PeleDiagram);
    enableZoom();
  },
} satisfies Theme;
