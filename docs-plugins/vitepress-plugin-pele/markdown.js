// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

/**
 * Renders 'mermaid' code fences with the PeleDiagram component.
 *
 * @param {import("markdown-it")} md
 */
export function pelePlugin(md) {
  const originalFence = md.renderer.rules.fence;
  md.renderer.rules.fence = (...args) => {
    const [tokens, idx] = args;
    const { info, content } = tokens[idx];

    if (info.trim() !== "mermaid") {
      return originalFence(...args);
    }

    return `<PeleDiagram source="${encodeURIComponent(content)}" />`;
  };
}
