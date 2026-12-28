// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

import "./zoom.css";

/**
 * Opens images of the page content in a fullscreen dialog on click.
 */
export function enableZoom() {
  // VitePress also renders the site without a browser at build time
  if (typeof document === "undefined") return;

  const dialog = document.createElement("dialog");
  dialog.className = "vp-zoom";
  dialog.addEventListener("click", () => dialog.close());
  document.body.append(dialog);

  document.addEventListener("click", ({ target }) => {
    if (!target.matches(".vp-doc img:not(a img)")) return;

    const image = new Image();
    image.src = target.src;
    image.alt = target.alt;

    dialog.replaceChildren(image);
    dialog.showModal();
    dialog.scrollTop = 0;

    // shrink images which are only slightly too tall instead of scrolling a bit
    void image.decode().then(() => {
      image.classList.toggle(
        "fit",
        dialog.scrollHeight < 1.5 * dialog.clientHeight
      );
    });
  });
}
