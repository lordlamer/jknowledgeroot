// Mermaid diagrams in the page view (roadmap 1.3). A code block with the language "mermaid" (<pre><code
// class="language-mermaid">) is drawn as a diagram above its hidden source. This module is loaded only by pages that
// contain such a block. The SVG that Mermaid produces is shown as an <img> (never inserted into the page), so
// nothing in it can run; Mermaid itself runs with securityLevel "strict" and without HTML labels.
import mermaid from 'mermaid';

const t = (key, fallback) => (window.krT ? window.krT(key, fallback) : fallback);
let counter = 0;
let theme = null;

const configure = () => {
  const wanted = document.body.classList.contains('kr-dark') ? 'dark' : 'default';
  if (wanted === theme) return;
  theme = wanted;
  mermaid.initialize({
    startOnLoad: false, securityLevel: 'strict', theme: wanted, htmlLabels: false,
    // Mermaid 12 lays out with ELK by default; the bundle leaves ELK out (license), so the classic dagre layout is used.
    layout: 'dagre', state: { layout: 'dagre' },
    flowchart: { htmlLabels: false }, fontFamily: 'Inter, system-ui, sans-serif'
  });
};

/** The SVG as an image with its own size (Mermaid sizes the SVG to its container, an image has none). */
const toImage = svg => {
  const doc = new DOMParser().parseFromString(svg, 'image/svg+xml');
  const root = doc.documentElement;
  const box = (root.getAttribute('viewBox') || '').trim().split(/[\s,]+/).map(Number);
  if (box.length === 4 && box.every(Number.isFinite)) {
    root.setAttribute('width', String(Math.ceil(box[2])));
    root.setAttribute('height', String(Math.ceil(box[3])));
  }
  root.removeAttribute('style');
  const img = document.createElement('img');
  img.src = URL.createObjectURL(new Blob([new XMLSerializer().serializeToString(root)], { type: 'image/svg+xml' }));
  img.alt = t('mermaid.diagram', 'Diagram');
  return img;
};

/** Draws every Mermaid block below {@code root} that is not drawn yet. */
export async function renderMermaid(root = document) {
  const blocks = [...root.querySelectorAll('article.kr-content pre > code.language-mermaid')]
    .map(code => code.parentElement)
    .filter(pre => !pre.dataset.krMermaid);
  if (!blocks.length) return;
  configure();
  for (const pre of blocks) {
    pre.dataset.krMermaid = 'pending';
    const source = pre.textContent;
    const figure = document.createElement('figure');
    figure.className = 'kr-mermaid';
    try {
      const { svg } = await mermaid.render(`kr-mermaid-${++counter}`, source);
      figure.append(toImage(svg));
      const toggle = document.createElement('button');
      toggle.type = 'button';
      toggle.className = 'kr-mermaid-toggle';
      toggle.textContent = t('mermaid.show-source', 'Show source');
      toggle.addEventListener('click', () => {
        const hidden = pre.hidden;
        pre.hidden = !hidden;
        toggle.textContent = hidden ? t('mermaid.hide-source', 'Hide source') : t('mermaid.show-source', 'Show source');
      });
      figure.append(toggle);
      pre.hidden = true;
      pre.dataset.krMermaid = 'drawn';
    } catch (error) {
      // Mermaid leaves its error drawing in the page; remove it and show the source with a short note.
      document.getElementById(`dkr-mermaid-${counter}`)?.remove();
      document.getElementById(`kr-mermaid-${counter}`)?.remove();
      const note = document.createElement('figcaption');
      note.className = 'kr-mermaid-error';
      note.textContent = t('mermaid.failed', 'This Mermaid diagram could not be drawn:') + ' '
        + String(error && error.message ? error.message : error).split('\n')[0];
      figure.append(note);
      pre.dataset.krMermaid = 'failed';
    }
    pre.before(figure);
  }
}
