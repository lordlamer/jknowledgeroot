// Import of an export archive or a Markdown/HTML file (R67). The file goes as raw request body, so the
// multipart limits for attachments do not apply; the server has its own limit for imports.
(function () {
    'use strict';
    function t(key, fallback) {
        return window.krT ? window.krT.apply(null, arguments) : fallback;
    }

    function text(tag, className, value) {
        var element = document.createElement(tag);
        if (className) element.className = className;
        if (value != null) element.textContent = value;
        return element;
    }

    function warning(item) {
        switch (item.code) {
            case 'user-missing': return t('import.warning.user-missing', '“{0}”: the user {1} does not exist here.', item.page, item.name);
            case 'group-missing': return t('import.warning.group-missing', '“{0}”: the group {1} does not exist here.', item.page, item.name);
            case 'permissions-inherit': return t('import.warning.permissions-inherit', '“{0}”: none of its own permissions could be taken over; it inherits.', item.page);
            case 'permissions-skipped': return t('import.warning.permissions-skipped', 'Page permissions were not taken over: only administrators can import them.');
            default: return item.code;
        }
    }

    function failure(status) {
        if ([400, 403, 404, 413].indexOf(status) >= 0) return t('import.error.' + status, 'The import failed.');
        return t('import.error.failed', 'The import failed. Please try again.');
    }

    document.addEventListener('submit', async function (event) {
        var form = event.target.closest && event.target.closest('form[data-kr-import]');
        if (!form) return;
        event.preventDefault();
        var input = form.querySelector('input[type=file]');
        var status = form.querySelector('[data-kr-import-status]');
        var button = form.querySelector('button[type=submit]');
        var file = input && input.files && input.files[0];
        if (!file) return;
        var params = new URLSearchParams({name: file.name});
        if (form.dataset.parent) params.set('parent', form.dataset.parent);
        if (form.dataset.space) params.set('space', form.dataset.space);
        var headers = {'Content-Type': 'application/octet-stream', 'Accept': 'application/json'};
        var token = document.querySelector('meta[name="_csrf"]');
        var header = document.querySelector('meta[name="_csrf_header"]');
        if (token && header) headers[header.content] = token.content;

        button.disabled = true;
        status.replaceChildren(text('p', 'text-muted', t('import.running', 'Importing {0} …', file.name)));
        try {
            var response = await fetch('/ui/import?' + params.toString(), {method: 'POST', body: file, headers: headers, credentials: 'same-origin'});
            if (!response.ok) {
                status.replaceChildren(text('p', 'alert alert-danger', failure(response.status)));
                return;
            }
            var result = await response.json();
            var done = text('div', 'alert alert-success');
            done.append(text('p', null, t('import.done', 'Imported {0} pages and {1} attachments.', result.pages, result.files)));
            var link = text('a', 'kr-btn', t('import.open', 'Open the imported page'));
            link.href = '/ui/page/' + result.pageId;
            link.setAttribute('hx-get', '/ui/page/' + result.pageId);
            link.setAttribute('hx-target', '#content');
            link.setAttribute('hx-push-url', 'true');
            done.append(link);
            status.replaceChildren(done);
            if (result.warnings && result.warnings.length) {
                var list = text('ul', 'alert alert-warning kr-import-warnings');
                result.warnings.forEach(function (item) { list.append(text('li', null, warning(item))); });
                status.append(list);
            }
            input.value = '';
            if (window.htmx) window.htmx.process(status);
            // The page tree shows the new pages (the sidebar listens for this event on the document).
            document.dispatchEvent(new CustomEvent('reload-sidebar'));
        } catch (error) {
            status.replaceChildren(text('p', 'alert alert-danger', t('import.error.network', 'The import failed. Check your connection and try again.')));
        } finally {
            button.disabled = false;
        }
    });
})();
