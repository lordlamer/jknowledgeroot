// Links to other pages in the editor (roadmap 1.3, page linking): suggestions after typing "[[", a "Link page"
// button and page suggestions in the link dialog. Suggestions come from /api/v1/pages/suggest (pages the user may
// read, names starting with the text first); a chosen page is linked as /ui/page/{id} with its current name.
import { Extension } from '@tiptap/core';
import { Plugin, PluginKey } from '@tiptap/pm/state';

const t = (key, fallback, ...args) => window.krT ? window.krT(key, fallback, ...args)
  : args.reduce((text, arg, i) => text.split(`{${i}}`).join(String(arg)), fallback);
const TRIGGER = /\[\[([^[\]\n]{0,60})$/;
const DELAY_MS = 150;

const pageHref = page => `/ui/page/${page.id}`;
const looksLikeAddress = value => /^(https?:|mailto:|\/|#)/i.test(value.trim()) || /^[\w.-]+\.[a-z]{2,}(\/|$)/i.test(value.trim());

/** Asks the server for pages; the last request wins. */
function searcher() {
  let timer = null, controller = null;
  return (query, done) => {
    clearTimeout(timer);
    if (controller) controller.abort();
    if (!query.trim()) { done([]); return; }
    timer = setTimeout(async () => {
      controller = new AbortController();
      try {
        const response = await fetch('/api/v1/pages/suggest?q=' + encodeURIComponent(query.trim()),
          { credentials: 'same-origin', headers: { Accept: 'application/json' }, signal: controller.signal });
        done(response.ok ? await response.json() : []);
      } catch (error) {
        if (error.name !== 'AbortError') done([]);
      }
    }, DELAY_MS);
  };
}

/** A list of pages to choose from, with keyboard selection; {@code onChoose} gets the page. */
function pageList(onChoose) {
  const list = document.createElement('ul');
  list.className = 'kr-page-picker-list';
  list.setAttribute('role', 'listbox');
  let pages = [], active = 0, message = '';
  const render = () => {
    list.replaceChildren();
    if (!pages.length) {
      const empty = document.createElement('li');
      empty.className = 'kr-page-picker-empty';
      empty.textContent = message;
      if (message) list.append(empty);
      return;
    }
    pages.forEach((page, index) => {
      const item = document.createElement('li');
      item.setAttribute('role', 'option');
      item.setAttribute('aria-selected', index === active ? 'true' : 'false');
      const name = document.createElement('span');
      name.className = 'kr-page-picker-name';
      name.textContent = page.name;
      const where = document.createElement('span');
      where.className = 'kr-page-picker-path';
      where.textContent = [page.space && page.space.name, ...(page.path || [])].filter(Boolean).join(' › ');
      item.append(name, where);
      item.addEventListener('mousedown', event => { event.preventDefault(); onChoose(page); });
      list.append(item);
    });
  };
  return {
    element: list,
    show(found, emptyText) { pages = found || []; active = 0; message = emptyText || ''; render(); },
    move(step) { if (pages.length) { active = (active + step + pages.length) % pages.length; render(); } },
    current() { return pages[active] || null; },
    size() { return pages.length; }
  };
}

/**
 * Typing "[[" opens a list of pages below the caret; the text after it searches, arrow keys choose, Enter or Tab
 * inserts the link, Escape closes the list.
 */
export const PageLinkSuggest = Extension.create({
  name: 'pageLinkSuggest',
  addProseMirrorPlugins() {
    const editor = this.editor;
    const key = new PluginKey('pageLinkSuggest');
    const search = searcher();
    let popup = null, list = null, range = null, dismissedAt = null, lastQuery = null;

    const close = () => {
      if (popup) popup.remove();
      popup = null; list = null; range = null; lastQuery = null;
    };
    const choose = page => {
      if (!range || !page) return;
      const { from, to } = range;
      close();
      editor.chain().focus().insertContentAt({ from, to }, [
        { type: 'text', text: page.name, marks: [{ type: 'link', attrs: { href: pageHref(page) } }] },
        { type: 'text', text: ' ' }
      ]).run();
    };
    const open = (view, from, query) => {
      if (!popup) {
        popup = document.createElement('div');
        popup.className = 'kr-page-picker kr-page-picker-inline';
        list = pageList(choose);
        popup.append(list.element);
        document.body.append(popup);
      }
      const coords = view.coordsAtPos(from);
      popup.style.left = `${Math.round(coords.left + window.scrollX)}px`;
      popup.style.top = `${Math.round(coords.bottom + window.scrollY + 4)}px`;
      if (query === lastQuery) return;
      lastQuery = query;
      if (!query.trim()) { list.show([], t('editor.page-link.type', 'Type the title of a page')); return; }
      list.show([], t('editor.page-link.searching', 'Searching…'));
      search(query, found => { if (list && lastQuery === query) list.show(found, t('editor.page-link.none', 'No page found')); });
    };

    return [new Plugin({
      key,
      view: () => ({
        update(view) {
          const { state } = view;
          const { selection } = state;
          if (!selection.empty || !view.hasFocus()) { close(); return; }
          const $from = selection.$from;
          const before = $from.parent.textBetween(Math.max(0, $from.parentOffset - 64), $from.parentOffset, '\n', '￼');
          const match = TRIGGER.exec(before);
          if (!match) { close(); dismissedAt = null; return; }
          const from = $from.pos - match[0].length;
          if (dismissedAt === from) return;
          range = { from, to: $from.pos };
          open(view, from, match[1]);
        },
        destroy: close
      }),
      props: {
        handleKeyDown(view, event) {
          if (!popup) return false;
          if (event.key === 'ArrowDown') { list.move(1); return true; }
          if (event.key === 'ArrowUp') { list.move(-1); return true; }
          if ((event.key === 'Enter' || event.key === 'Tab') && list.size()) { choose(list.current()); return true; }
          if (event.key === 'Escape') { dismissedAt = range && range.from; close(); return true; }
          return false;
        },
        handleDOMEvents: { blur: () => { setTimeout(close, 150); return false; } }
      }
    })];
  }
});

/**
 * The link dialog of the toolbar: an address, or a page title to search. {@code pagesFirst} opens it for linking
 * a page ("Link page" button). Without selected text the chosen page's name is inserted as the link text.
 */
export function openLinkDialog(editor, anchor, { pagesFirst = false, safeUrl } = {}) {
  document.querySelectorAll('.kr-link-dialog').forEach(dialog => dialog.remove());
  const current = editor.getAttributes('link').href || '';
  const dialog = document.createElement('div');
  dialog.className = 'kr-page-picker kr-link-dialog';
  dialog.setAttribute('role', 'dialog');
  dialog.setAttribute('aria-label', pagesFirst ? t('editor.page-link', 'Link page') : t('editor.link', 'Link'));
  const input = document.createElement('input');
  input.type = 'text';
  input.className = 'kr-link-dialog-input';
  input.value = current;
  input.placeholder = pagesFirst ? t('editor.page-link.placeholder', 'Search for a page title')
    : t('editor.link.placeholder', 'Address or page title');
  input.setAttribute('aria-label', input.placeholder);
  const search = searcher();
  const close = () => { dialog.remove(); document.removeEventListener('mousedown', outside, true); editor.commands.focus(); };
  const linkTo = (href, text) => {
    const chain = editor.chain().focus().extendMarkRange('link');
    if (editor.state.selection.empty && !editor.isActive('link') && text) {
      chain.insertContent([{ type: 'text', text, marks: [{ type: 'link', attrs: { href } }] }, { type: 'text', text: ' ' }]).run();
    } else {
      chain.setLink({ href }).run();
    }
    dialog.remove();
    document.removeEventListener('mousedown', outside, true);
  };
  const list = pageList(page => linkTo(pageHref(page), page.name));
  const actions = document.createElement('div');
  actions.className = 'kr-link-dialog-actions';
  const apply = document.createElement('button');
  apply.type = 'button';
  apply.textContent = t('editor.link.apply', 'Apply');
  const remove = document.createElement('button');
  remove.type = 'button';
  remove.textContent = t('editor.link.remove', 'Remove link');
  remove.hidden = !current;
  const cancel = document.createElement('button');
  cancel.type = 'button';
  cancel.textContent = t('editor.link.cancel', 'Cancel');
  actions.append(apply, remove, cancel);
  dialog.append(input, list.element, actions);

  const submit = () => {
    const value = input.value.trim();
    if (!value) { editor.chain().focus().extendMarkRange('link').unsetLink().run(); close(); return; }
    if (!looksLikeAddress(value) && list.size()) { const page = list.current(); linkTo(pageHref(page), page.name); return; }
    const href = /^[\w.-]+\.[a-z]{2,}(\/|$)/i.test(value) ? `https://${value}` : value;
    if (safeUrl && !safeUrl(href)) { input.setCustomValidity(t('editor.link.invalid', 'Enter an http, https or mailto address.')); input.reportValidity(); return; }
    linkTo(href, value);
  };
  const update = () => {
    input.setCustomValidity('');
    const value = input.value.trim();
    if (!value || looksLikeAddress(value)) { list.show([], ''); return; }
    list.show([], t('editor.page-link.searching', 'Searching…'));
    search(value, found => list.show(found, t('editor.page-link.none', 'No page found')));
  };
  input.addEventListener('input', update);
  input.addEventListener('keydown', event => {
    if (event.key === 'ArrowDown') { event.preventDefault(); list.move(1); }
    else if (event.key === 'ArrowUp') { event.preventDefault(); list.move(-1); }
    else if (event.key === 'Enter') { event.preventDefault(); submit(); }
    else if (event.key === 'Escape') { event.preventDefault(); close(); }
  });
  apply.addEventListener('click', submit);
  remove.addEventListener('click', () => { editor.chain().focus().extendMarkRange('link').unsetLink().run(); close(); });
  cancel.addEventListener('click', close);
  const outside = event => { if (!dialog.contains(event.target) && event.target !== anchor) close(); };
  document.addEventListener('mousedown', outside, true);

  const box = anchor.getBoundingClientRect();
  dialog.style.left = `${Math.round(box.left + window.scrollX)}px`;
  dialog.style.top = `${Math.round(box.bottom + window.scrollY + 4)}px`;
  document.body.append(dialog);
  if (pagesFirst && looksLikeAddress(input.value)) input.value = '';
  input.focus();
  input.select();
  update();
}
