// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

import type MarkdownIt from "markdown-it";

/**
 * Renders 'mermaid' code fences with the PeleDiagram component.
 */
export function pelePlugin(md: MarkdownIt) {
  const originalFence = md.renderer.rules.fence!;
  md.renderer.rules.fence = (...args) => {
    const [tokens, idx] = args;
    const { info, content } = tokens[idx];

    if (info.trim() !== "mermaid") {
      return originalFence(...args);
    }

    // encoded so the source survives as an HTML attribute in the Vue template
    return `<PeleDiagram source="${encodeURIComponent(content)}" />`;
  };
}
