// https://vitepress.dev/guide/custom-theme
import DefaultTheme from "vitepress/theme";
import type { Theme } from "vitepress";
import "./style.css";

const FULLSCREEN_CLASS = "mermaid-fullscreen";

function closeFullscreenDiagrams() {
  document
    .querySelectorAll(`.mermaid.${FULLSCREEN_CLASS}`)
    .forEach((element) => element.classList.remove(FULLSCREEN_CLASS));
  document.body.classList.remove("mermaid-fullscreen-open");
}

// Opens a Mermaid diagram as a fullscreen overlay on click and closes it on a second click or Escape.
function registerDiagramFullscreen() {
  document.addEventListener("click", (event) => {
    const diagram = (event.target as Element | null)?.closest(".mermaid");
    if (!diagram) {
      return;
    }
    const open = diagram.classList.contains(FULLSCREEN_CLASS);
    closeFullscreenDiagrams();
    if (!open) {
      diagram.classList.add(FULLSCREEN_CLASS);
      document.body.classList.add("mermaid-fullscreen-open");
    }
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      closeFullscreenDiagrams();
    }
  });
}

export default {
  extends: DefaultTheme,
  enhanceApp({ router }) {
    if (typeof window === "undefined") {
      return;
    }
    registerDiagramFullscreen();
    router.onAfterRouteChange = closeFullscreenDiagrams;
  },
} satisfies Theme;
