/*
 * Searchable multi-selects with chips (Tom Select) for group memberships on the admin pages.
 *
 * <select multiple data-kr-select> is enhanced in place, so the form still posts the chosen values
 * under the select's name. With data-search-url the options come from the server, already on focus (first users alphabetically) and then as the user types:
 * the URL gets ?q=<text> and answers [{id, login, name, active}]. The texts come from data attributes
 * (data-no-results, data-remove-label) so that they follow the page language.
 */
(function () {
    'use strict';

    function label(option) {
        return option.name ? option.login + ' (' + option.name + ')' : option.login;
    }

    function enhance(select) {
        if (select.tomselect || typeof TomSelect === 'undefined') return;
        var url = select.dataset.searchUrl;
        var noResults = select.dataset.noResults || 'No matches';
        var options = {
            plugins: {remove_button: {title: select.dataset.removeLabel || 'Remove'}},
            hidePlaceholder: true,
            closeAfterSelect: false,
            maxOptions: 50,
            render: {
                no_results: function (data, escape) {
                    return '<div class="no-results">' + escape(noResults) + '</div>';
                }
            }
        };
        if (url) {
            Object.assign(options, {
                valueField: 'id',
                labelField: 'label',
                searchField: [],
                loadThrottle: 250,
                // The server filters already; keep its order and every result it sends.
                score: function () { return function () { return 1; }; },
                // Like a plain select: focusing the field already lists the first users, typing narrows it.
                preload: 'focus',
                shouldLoad: function () { return true; },
                load: function (query, callback) {
                    var self = this;
                    fetch(url + '?q=' + encodeURIComponent(query.trim()), {
                        headers: {'Accept': 'application/json'},
                        credentials: 'same-origin'
                    }).then(function (response) {
                        return response.ok ? response.json() : [];
                    }).then(function (users) {
                        // Results of an earlier text would otherwise stay in the list.
                        self.clearOptions();
                        callback(users.map(function (user) {
                            return Object.assign({label: label(user)}, user);
                        }));
                    }).catch(function () { callback(); });
                }
            });
            options.render.option = function (user, escape) {
                // Members already in the group come from the page's <option> elements and carry only the label.
                if (!user.login) return '<div>' + escape(user.label) + '</div>';
                return '<div><strong>' + escape(user.login) + '</strong>'
                    + (user.name ? ' <span class="kr-ts-hint">' + escape(user.name) + '</span>' : '') + '</div>';
            };
            options.render.item = function (user, escape) {
                return '<div>' + escape(user.label || user.login) + '</div>';
            };
        }
        new TomSelect(select, options);
    }

    function enhanceAll(root) {
        if (!root || !root.querySelectorAll) return;
        if (root.matches && root.matches('select[data-kr-select]')) enhance(root);
        root.querySelectorAll('select[data-kr-select]').forEach(enhance);
    }

    document.addEventListener('DOMContentLoaded', function () { enhanceAll(document); });
    // htmx swaps the page content; new selects arrive with htmx:after:process.
    document.addEventListener('htmx:after:process', function (event) { enhanceAll(event.target); });
})();
