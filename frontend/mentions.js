// Mentions in the page editor (roadmap 1.3): typing "@" and the start of a login lists users who may read the page
// (the form's data-mention-url, the same suggestions as the comment field); the chosen user becomes a mention,
// stored as <span class="kr-mention" data-mention="login">@login</span>. Publishing a page tells newly mentioned users.
import { Extension, Node, mergeAttributes } from '@tiptap/core';
import { Plugin, PluginKey } from '@tiptap/pm/state';

const t = (key, fallback, ...args) => window.krT ? window.krT(key, fallback, ...args)
  : args.reduce((text, arg, i) => text.split(`{${i}}`).join(String(arg)), fallback);
// "@" at the start or after a character that may not precede a mention (see NotificationService), then the login so far.
const TRIGGER = /(^|[^\w.@/-])@([A-Za-z0-9._-]{0,63})$/;
const LOGIN = /^[A-Za-z0-9][A-Za-z0-9._-]{0,62}[A-Za-z0-9]$/;
const DELAY_MS = 150;

/** The mention itself: one unit in the text that is removed as a whole. */
export const Mention = Node.create({
  name: 'mention',
  group: 'inline',
  inline: true,
  atom: true,
  selectable: false,
  addAttributes() {
    return {
      login: {
        default: null,
        parseHTML: element => element.getAttribute('data-mention'),
        renderHTML: attributes => ({ 'data-mention': attributes.login })
      }
    };
  },
  parseHTML() {
    return [{ tag: 'span[data-mention]', getAttrs: element => LOGIN.test(element.getAttribute('data-mention') || '') ? null : false }];
  },
  renderHTML({ node, HTMLAttributes }) {
    return ['span', mergeAttributes({ class: 'kr-mention' }, HTMLAttributes), '@' + node.attrs.login];
  },
  renderText({ node }) {
    return '@' + node.attrs.login;
  }
});

/** The list of users below the caret, with keyboard selection like the page suggestions after "[[". */
export const MentionSuggest = Extension.create({
  name: 'mentionSuggest',
  addOptions() {
    return { url: null };
  },
  addProseMirrorPlugins() {
    const editor = this.editor;
    const url = this.options.url;
    if (!url) return [];
    let popup = null, list = null, users = [], active = 0, range = null, dismissedAt = null, lastQuery = null;
    let timer = null, controller = null;

    const close = () => {
      clearTimeout(timer);
      if (controller) controller.abort();
      if (popup) popup.remove();
      popup = null; list = null; users = []; range = null; lastQuery = null;
    };
    const render = () => {
      if (!list) return;
      list.replaceChildren();
      popup.hidden = !users.length;
      users.forEach((user, index) => {
        const item = document.createElement('li');
        item.setAttribute('role', 'option');
        item.setAttribute('aria-selected', index === active ? 'true' : 'false');
        const login = document.createElement('span');
        login.className = 'kr-page-picker-name';
        login.textContent = '@' + user.login;
        item.append(login);
        if (user.name) {
          const name = document.createElement('span');
          name.className = 'kr-page-picker-path';
          name.textContent = user.name;
          item.append(name);
        }
        item.addEventListener('mousedown', event => { event.preventDefault(); choose(user); });
        list.append(item);
      });
    };
    const choose = user => {
      if (!range || !user) return;
      const { from, to } = range;
      close();
      editor.chain().focus().insertContentAt({ from, to }, [
        { type: 'mention', attrs: { login: user.login } },
        { type: 'text', text: ' ' }
      ]).run();
    };
    const load = query => {
      clearTimeout(timer);
      if (controller) controller.abort();
      timer = setTimeout(async () => {
        controller = new AbortController();
        try {
          const response = await fetch(url + '?q=' + encodeURIComponent(query),
            { credentials: 'same-origin', headers: { Accept: 'application/json' }, signal: controller.signal });
          const found = response.ok ? await response.json() : [];
          if (list && lastQuery === query) { users = found; active = 0; render(); }
        } catch (error) {
          if (error.name !== 'AbortError' && list) { users = []; render(); }
        }
      }, DELAY_MS);
    };
    const open = (view, from, query) => {
      if (!popup) {
        popup = document.createElement('div');
        popup.className = 'kr-page-picker kr-page-picker-inline kr-mention-picker';
        popup.hidden = true;
        list = document.createElement('ul');
        list.className = 'kr-page-picker-list';
        list.setAttribute('role', 'listbox');
        list.setAttribute('aria-label', t('mention.suggestions', 'Mention suggestions'));
        popup.append(list);
        document.body.append(popup);
      }
      const coords = view.coordsAtPos(from);
      popup.style.left = `${Math.round(coords.left + window.scrollX)}px`;
      popup.style.top = `${Math.round(coords.bottom + window.scrollY + 4)}px`;
      if (query === lastQuery) return;
      lastQuery = query;
      load(query);
    };

    return [new Plugin({
      key: new PluginKey('mentionSuggest'),
      view: () => ({
        update(view) {
          const { selection } = view.state;
          if (!selection.empty || !view.hasFocus()) { close(); return; }
          const $from = selection.$from;
          const before = $from.parent.textBetween(Math.max(0, $from.parentOffset - 70), $from.parentOffset, '\n', '￼');
          const match = TRIGGER.exec(before);
          if (!match) { close(); dismissedAt = null; return; }
          const from = $from.pos - match[2].length - 1;
          if (dismissedAt === from) return;
          range = { from, to: $from.pos };
          open(view, from, match[2]);
        },
        destroy: close
      }),
      props: {
        handleKeyDown(view, event) {
          if (!popup || popup.hidden) return false;
          if (event.key === 'ArrowDown') { active = (active + 1) % users.length; render(); return true; }
          if (event.key === 'ArrowUp') { active = (active - 1 + users.length) % users.length; render(); return true; }
          if (event.key === 'Enter' || event.key === 'Tab') { choose(users[active]); return true; }
          if (event.key === 'Escape') { dismissedAt = range && range.from; close(); return true; }
          return false;
        },
        handleDOMEvents: { blur: () => { setTimeout(close, 150); return false; } }
      }
    })];
  }
});
