// draw.io diagrams in the editor (roadmap 1.3). The draw.io editor runs in embed mode in a full-window frame
// (address from KR_DRAWIO_URL, on the edit form as data-drawio); the diagram reaches Knowledgeroot only as a PNG
// with its embedded model, stored as a "*.drawio.png" attachment of the page and shown as an ordinary image.
// Editing a diagram replaces the content of the same attachment.
const t = (key, fallback, ...args) => window.krT ? window.krT(key, fallback, ...args)
  : args.reduce((text, arg, i) => text.split(`{${i}}`).join(String(arg)), fallback);
const DIAGRAM = /^\/ui\/file\/(\d{1,10})\/download\/([^?#]*\.drawio\.png)$/i;

/** The attachment id of a diagram image address, or null. */
export const diagramId = src => {
  const match = DIAGRAM.exec(src || '');
  return match ? Number(match[1]) : null;
};

const csrfHeaders = () => {
  const token = document.querySelector('meta[name="_csrf"]');
  const header = document.querySelector('meta[name="_csrf_header"]');
  return token && header ? { [header.content]: token.content } : {};
};

const dataUrlToBlob = async dataUrl => (await fetch(dataUrl)).blob();
const blobToDataUrl = blob => new Promise((resolve, reject) => {
  const reader = new FileReader();
  reader.onload = () => resolve(reader.result);
  reader.onerror = () => reject(reader.error);
  reader.readAsDataURL(blob);
});

/** Shows the new content of a replaced diagram right away (same address, so the browser would keep the old one). */
const refreshImages = (editor, url) => {
  for (const img of editor.view.dom.querySelectorAll('img')) {
    if (img.getAttribute('src') === url) img.src = `${url}#v${Date.now()}`;
  }
};

/**
 * Opens draw.io for a new diagram or for the diagram image {@code existing} ({ id, src }). {@code form} is the
 * page's edit form (data-drawio, data-page-id).
 */
export function openDrawio(editor, form, existing = null) {
  const base = form.dataset.drawio;
  const pageId = form.dataset.pageId;
  if (!base || !pageId) return;
  const origin = new URL(base).origin;
  const params = new URLSearchParams({ embed: '1', proto: 'json', spin: '1', ui: 'min', saveAndExit: '1', noSaveBtn: '0',
    lang: (document.documentElement.lang || 'en').slice(0, 2) });
  const overlay = document.createElement('div');
  overlay.className = 'kr-drawio-overlay';
  overlay.setAttribute('role', 'dialog');
  overlay.setAttribute('aria-label', t('editor.diagram', 'Diagram'));
  const frame = document.createElement('iframe');
  frame.className = 'kr-drawio-frame';
  frame.title = t('editor.diagram', 'Diagram');
  frame.src = `${base}/?${params}`;
  overlay.append(frame);
  document.body.append(overlay);
  document.body.classList.add('kr-drawio-open');

  let fileId = existing ? existing.id : null;
  let exitAfterSave = false;
  const post = message => frame.contentWindow.postMessage(JSON.stringify(message), origin);
  const close = () => {
    window.removeEventListener('message', receive);
    overlay.remove();
    document.body.classList.remove('kr-drawio-open');
    editor.commands.focus();
  };
  const fail = () => {
    post({ action: 'spinner', show: false });
    window.alert(t('editor.diagram.failed', 'The diagram could not be saved. Please try again.'));
  };
  const store = async dataUrl => {
    const body = await dataUrlToBlob(dataUrl);
    const url = fileId ? `/api/v1/files/${fileId}/diagram` : `/api/v1/pages/${pageId}/diagrams`;
    const response = await fetch(url, {
      method: fileId ? 'PUT' : 'POST', body, credentials: 'same-origin',
      headers: { 'Content-Type': 'image/png', Accept: 'application/json', ...csrfHeaders() }
    });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const diagram = await response.json();
    if (fileId) refreshImages(editor, diagram.url);
    else editor.chain().focus().setImage({ src: diagram.url, alt: diagram.name }).run();
    fileId = diagram.id;
  };
  async function receive(event) {
    if (event.origin !== origin || event.source !== frame.contentWindow || typeof event.data !== 'string') return;
    let message;
    try { message = JSON.parse(event.data); } catch { return; }
    if (message.event === 'init') {
      if (existing) {
        try {
          const response = await fetch(existing.src, { credentials: 'same-origin' });
          post({ action: 'load', autosave: 0, xmlpng: await blobToDataUrl(await response.blob()) });
        } catch {
          post({ action: 'load', autosave: 0, xml: '' });
        }
      } else {
        post({ action: 'load', autosave: 0, xml: '' });
      }
    } else if (message.event === 'save') {
      exitAfterSave = !!message.exit;
      post({ action: 'export', format: 'xmlpng', xml: message.xml, scale: 2, spinKey: 'saving' });
    } else if (message.event === 'export') {
      try {
        await store(message.data);
        if (exitAfterSave) close();
        else post({ action: 'status', message: t('editor.diagram.saved', 'Saved'), modified: false });
      } catch {
        fail();
      }
    } else if (message.event === 'exit') {
      close();
    }
  }
  window.addEventListener('message', receive);
}

/** Double-clicking a diagram image in the editor opens it in draw.io. */
export function editDiagramsOnDoubleClick(surface, getEditor, form) {
  if (!form || !form.dataset.drawio || !form.dataset.pageId) return;
  surface.addEventListener('dblclick', event => {
    const img = event.target.closest && event.target.closest('img');
    const editor = getEditor();
    if (!img || !editor || !editor.isEditable) return;
    const src = img.getAttribute('src').replace(/#.*$/, '');
    const id = diagramId(src);
    if (id == null) return;
    event.preventDefault();
    openDrawio(editor, form, { id, src });
  });
}

/** The diagram selected in the editor (an image node), or null. */
export function selectedDiagram(editor) {
  const node = editor.state.selection.node;
  if (!node || node.type.name !== 'image') return null;
  const src = node.attrs.src || '';
  const id = diagramId(src);
  return id == null ? null : { id, src };
}

/**
 * Opens the diagram named in the address (?diagram=<attachment id>, set by "Edit diagram" in the page view) once
 * the editor holds it; with live editing the content can arrive a moment after the editor starts.
 */
export function openRequestedDiagram(editor, form) {
  const params = new URLSearchParams(window.location.search);
  const wanted = Number(params.get('diagram'));
  if (!Number.isInteger(wanted) || wanted <= 0) return;
  params.delete('diagram');
  const query = params.toString();
  window.history.replaceState(window.history.state, '', window.location.pathname + (query ? `?${query}` : '') + window.location.hash);
  const find = () => {
    let found = null;
    editor.state.doc.descendants(node => {
      if (found) return false;
      if (node.type.name === 'image' && diagramId(node.attrs.src) === wanted) found = { id: wanted, src: node.attrs.src };
      return !found;
    });
    return found;
  };
  const open = diagram => { if (!editor.isDestroyed) openDrawio(editor, form, diagram); };
  const now = find();
  if (now) { open(now); return; }
  const started = Date.now();
  const wait = () => {
    const diagram = find();
    if (diagram || Date.now() - started > 10000) editor.off('update', wait);
    if (diagram) open(diagram);
  };
  editor.on('update', wait);
}
