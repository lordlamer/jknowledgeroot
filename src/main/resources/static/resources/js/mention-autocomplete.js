/*
 * Mention suggestions in the comment field (roadmap 1.3).
 *
 * A <textarea data-mention-url> lists matching users while "@" and the start of a login are typed before the cursor.
 * The URL gets ?q=<text> and answers [{login, name}] with users who may read the page. Arrow keys move through the
 * list, Enter or Tab inserts "@login ", Escape closes it; a click works too. The listeners sit on the document, so the
 * comment section can be swapped by htmx without setting anything up again.
 */
(function () {
    'use strict';

    // "@" at the start or after a character that may not precede a mention (see NotificationService), then the login so far.
    var TRIGGER = /(^|[^\w.@\/-])@([A-Za-z0-9._-]{0,63})$/;
    var DELAY = 150;
    var state = null; // {textarea, list, items, active, start, timer, request}
    var counter = 0;

    function close() {
        if (!state) return;
        clearTimeout(state.timer);
        state.list.remove();
        state.textarea.removeAttribute('aria-controls');
        state.textarea.removeAttribute('aria-activedescendant');
        state = null;
    }

    function open(textarea) {
        if (state && state.textarea === textarea) return state;
        close();
        var list = document.createElement('ul');
        list.className = 'kr-mention-list';
        list.id = 'kr-mention-list-' + (++counter);
        list.setAttribute('role', 'listbox');
        list.setAttribute('aria-label', krT('mention.suggestions', 'Mention suggestions'));
        list.hidden = true;
        // Keep the focus in the field while an entry is clicked.
        list.addEventListener('mousedown', function (event) { event.preventDefault(); });
        list.addEventListener('click', function (event) {
            var item = event.target.closest('li[role=option]');
            if (item && state) choose(Number(item.dataset.index));
        });
        textarea.insertAdjacentElement('afterend', list);
        textarea.setAttribute('aria-controls', list.id);
        state = {textarea: textarea, list: list, items: [], active: 0, start: -1, timer: null, request: 0};
        return state;
    }

    function query(textarea) {
        var before = textarea.value.slice(0, textarea.selectionStart);
        if (textarea.selectionStart !== textarea.selectionEnd) return null;
        var match = TRIGGER.exec(before);
        if (!match) return null;
        return {term: match[2], start: before.length - match[2].length - 1};
    }

    function update(textarea) {
        var found = query(textarea);
        if (!found) { close(); return; }
        var current = open(textarea);
        current.start = found.start;
        clearTimeout(current.timer);
        current.timer = setTimeout(function () { load(current, found.term); }, DELAY);
    }

    function load(current, term) {
        var request = ++current.request;
        fetch(current.textarea.dataset.mentionUrl + '?q=' + encodeURIComponent(term), {
            headers: {'Accept': 'application/json'},
            credentials: 'same-origin'
        }).then(function (response) {
            return response.ok ? response.json() : [];
        }).then(function (users) {
            // A later keystroke or a closed list makes this answer stale.
            if (state !== current || request !== current.request) return;
            render(current, users);
        }).catch(function () {
            if (state === current) close();
        });
    }

    function render(current, users) {
        current.items = users;
        current.active = 0;
        current.list.replaceChildren();
        if (!users.length) {
            current.list.hidden = true;
            current.textarea.removeAttribute('aria-activedescendant');
            return;
        }
        users.forEach(function (user, index) {
            var item = document.createElement('li');
            item.setAttribute('role', 'option');
            item.id = current.list.id + '-' + index;
            item.dataset.index = String(index);
            var login = document.createElement('span');
            login.className = 'kr-mention-login';
            login.textContent = '@' + user.login;
            item.append(login);
            if (user.name) {
                var name = document.createElement('span');
                name.className = 'kr-mention-name';
                name.textContent = user.name;
                item.append(name);
            }
            current.list.append(item);
        });
        // Right below the field, which may have been resized.
        current.list.style.top = (current.textarea.offsetTop + current.textarea.offsetHeight + 4) + 'px';
        current.list.hidden = false;
        highlight(current);
    }

    function highlight(current) {
        Array.prototype.forEach.call(current.list.children, function (item, index) {
            item.setAttribute('aria-selected', index === current.active ? 'true' : 'false');
        });
        var active = current.list.children[current.active];
        if (active) {
            current.textarea.setAttribute('aria-activedescendant', active.id);
            active.scrollIntoView({block: 'nearest'});
        }
    }

    function choose(index) {
        var current = state;
        var user = current && current.items[index];
        if (!user) return;
        var textarea = current.textarea;
        var end = textarea.selectionStart;
        var after = textarea.value.slice(end);
        var insert = '@' + user.login + (/^\s/.test(after) ? '' : ' ');
        textarea.value = textarea.value.slice(0, current.start) + insert + after;
        var caret = current.start + insert.length;
        textarea.setSelectionRange(caret, caret);
        close();
        textarea.focus();
    }

    function isField(target) {
        return target instanceof HTMLTextAreaElement && target.dataset.mentionUrl;
    }

    document.addEventListener('input', function (event) {
        if (isField(event.target)) update(event.target);
    });

    document.addEventListener('keydown', function (event) {
        if (!state || event.target !== state.textarea || state.list.hidden) return;
        var count = state.items.length;
        if (event.key === 'ArrowDown') {
            state.active = (state.active + 1) % count;
            highlight(state);
        } else if (event.key === 'ArrowUp') {
            state.active = (state.active - 1 + count) % count;
            highlight(state);
        } else if ((event.key === 'Enter' && !event.shiftKey && !event.ctrlKey && !event.metaKey) || event.key === 'Tab') {
            choose(state.active);
        } else if (event.key === 'Escape') {
            close();
        } else {
            return;
        }
        event.preventDefault();
        event.stopPropagation();
    });

    // Moving the cursor away from the mention, or leaving the field, closes the list.
    document.addEventListener('keyup', function (event) {
        if (isField(event.target) && /^(ArrowLeft|ArrowRight|Home|End)$/.test(event.key)) update(event.target);
    });
    document.addEventListener('click', function (event) {
        if (!state) return;
        if (event.target === state.textarea) update(state.textarea);
        else if (!state.list.contains(event.target)) close();
    });
    document.addEventListener('focusout', function (event) {
        if (state && event.target === state.textarea) close();
    });
    // Other parts of the page (the page tree, the bell) are swapped too; only a replaced comment field ends the list.
    document.addEventListener('htmx:after:swap', function () {
        if (state && !state.textarea.isConnected) close();
    });
})();
