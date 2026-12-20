# MCP-Server für KI-Assistenten

Knowledgeroot bietet einen Server nach dem Model Context Protocol (MCP), über
den KI-Assistenten wie Claude (claude.ai, Claude Desktop, Claude Code) im Namen
eines Benutzers suchen, lesen und auf Wunsch schreiben. Der Assistent meldet
sich per OAuth 2.1 an; es gibt keine API-Schlüssel und keine zusätzlichen
Konten. Jeder Aufruf läuft mit den Space- und Seitenrechten des Benutzers, der
den Assistenten verbunden hat.

## Einschalten

1. Admin → Settings → **MCP server for AI assistants** aktivieren. Solange der
   Server aus ist, antworten `/mcp`, die OAuth-Routen und die
   Metadata-Dokumente mit `404`; bestehende Verbindungen enden damit sofort.
2. **Allowed assistant hosts** nennt die Hosts, zu denen ein Assistent nach
   der Anmeldung zurückgeleitet werden darf (Standard `claude.ai` und
   `*.claude.ai`). Assistenten auf dem Rechner des Benutzers (`localhost`,
   `127.0.0.1`, beliebiger Port) sind immer erlaubt. Andere Anbieter werden
   hier eingetragen, etwa `chatgpt.com`.
3. `KR_PUBLIC_URL` sollte die öffentliche HTTPS-Origin nennen (ohne Unterpfad).
   Sie wird als Aussteller und Zielgruppe in die Tokens geschrieben; ohne
   Angabe wird die Origin aus jedem Request abgeleitet, was hinter einem Proxy
   die korrekte `server.forward-headers-strategy` voraussetzt (siehe
   [production.md](production.md#https-proxy-vertrauen-und-cookies)).

Die Server-URL für Assistenten lautet `https://<host>/mcp`; die
Einstellungsseite zeigt sie an.

## Verbinden

- **claude.ai / Claude Desktop:** Settings → Connectors → *Add custom
  connector*, URL `https://<host>/mcp`, kein Client-ID/Secret nötig. Beim
  ersten Gebrauch öffnet sich der Knowledgeroot-Login (inklusive zweitem
  Faktor), danach die Zustimmungsseite.
- **Claude Code:** `claude mcp add --transport http knowledgeroot
  https://<host>/mcp`, danach `/mcp` in der Sitzung und *Authenticate*.
- Andere MCP-Clients mit OAuth-Unterstützung funktionieren, sobald ihr
  Rückkehr-Host freigegeben ist.

Auf der Zustimmungsseite entscheidet der Benutzer, ob der Assistent nur lesen
(`mcp:read`) oder auch schreiben darf (`mcp:write`: Seiten anlegen und
bearbeiten, Kommentare). Schreiben ist standardmäßig abgewählt. Wer später
schreiben möchte, verbindet den Assistenten neu und wählt es an; die
Zustimmung wird je Assistent gemerkt.

Im Profil unter **Connected assistants** sieht jeder Benutzer seine
Verbindungen (Name, Zugriff, Verbunden seit, gültig bis) und kann sie
trennen. Ein Passwortwechsel beendet alle Verbindungen des Benutzers;
deaktivierte oder gelöschte Konten verlieren den Zugriff mit dem nächsten
Aufruf.

## Werkzeuge

Lesend (Scope `mcp:read`):

| Tool | Zweck |
|---|---|
| `list_spaces` | Betretbare Spaces mit id, key, name, description |
| `get_space(id)` | Beschreibung, Homepage, eigene Rechte im Space |
| `search_pages(query, space?, start?, label?, changed_since?, changed_by?)` | Volltextsuche über Titel, Inhalt, Labels und Anhangstexte (R68), beste Treffer zuerst, 20 je Aufruf mit Pfad, Space, Ausschnitt und `attachment` (Datei, wenn nur ein Anhang passt); Filter nach Label, Änderungsdatum (YYYY-MM-DD) und Login des letzten Bearbeiters |
| `get_page(id, format?)` | Seite mit Breadcrumb, Labels, Inhalt (Markdown, mit `format=html` HTML), Revision, Link, Anzahl Kommentare und Anhänge |
| `list_pages(parent?, space?)` | Unterseiten einer Seite oder Hauptseiten eines Space (50 je Aufruf) |
| `get_tree(parent?, space?, depth?)` | Teilbaum als verschachtelte Knoten, bis 4 Ebenen und 500 Knoten |
| `list_starred()` | Favoriten des Benutzers |
| `list_watched()` | Beobachtete Seiten und Spaces |
| `list_notifications(start?, mark_read?)` | Benachrichtigungen, neueste zuerst, 50 je Aufruf, mit Zahl ungelesener; `mark_read=true` markiert alle als gelesen und braucht `mcp:write` |
| `list_comments(page)` | Kommentare einer Seite |
| `recent_changes(space?, since?, start?)` | Zuletzt geänderte Seiten, neueste zuerst |
| `list_labels(space?)` | Labels mit Seitenzahl, nur über lesbare Seiten gezählt |
| `pages_by_label(label, space?, start?)` | Seiten mit einem Label |
| `list_templates(space?, format?)` | Seitenvorlagen eines Space mit Name, Labels und Inhalt (R65) |
| `list_attachments(page)` | Anhänge mit Größe, Typ und Download-Link |
| `get_attachment(id, max_chars?)` | Text eines Anhangs: Text, Markdown, CSV, JSON, XML, HTML (als Markdown) und PDF, bis 100.000 Zeichen und 10 MB; andere Typen nur mit Link |
| `get_history(page, start?)` | Gespeicherte Versionen mit History-ID; gelöschte Seiten sehen nur Administratoren |
| `get_revision(page, history_id, format?)` | Eine frühere Version mit Inhalt |
| `compare_revisions(page, from, to?)` | Wortweise Unterschiede von Name und Text zweier Versionen oder zur aktuellen Seite |

Schreibend (Scope `mcp:write`):

| Tool | Zweck |
|---|---|
| `create_page(name?, content?, parent?, space?, labels?, format?, draft?, template?)` | Neue Seite unter einer Elternseite oder als Hauptseite; `draft=true` legt einen Entwurf an, den nur Bearbeiter sehen; `template` (ID aus `list_templates`) liefert Name, Inhalt und Labels, soweit sie nicht angegeben sind – ohne Vorlage bleibt `content` Pflicht |
| `update_page(id, revision, name?, content?, labels?, format?, publish?)` | Schreibt in die Arbeitskopie der Seite (R62), die Leser nicht sehen; `publish=true` veröffentlicht sofort als neue Version. Revisionsprüfung; ausgelassene Felder bleiben |
| `publish_page(id, revision)` | Veröffentlicht die Arbeitskopie oder einen Entwurf |
| `set_labels(id, revision, labels)` | Labels ersetzen |
| `add_comment(page, text)`, `delete_comment(page, comment_id)` | Kommentare im Namen des Benutzers |
| `star_page(id, starred?)` | Favorit setzen oder entfernen |
| `watch(page? \| space?, watching?)` | Seite oder Space beobachten, mit `watching=false` beenden; braucht Leserecht |
| `delete_page(id, revision)`, `restore_page(id, revision, history_id?)` | Mit allen Unterseiten in den Papierkorb des Space (Wiederherstellen dort, endgültig nach `KR_TRASH_RETENTION`); `restore_page` holt für Administratoren die Seite selbst zurück, Bearbeiter stellen frühere Versionen her |
| `move_page(id, parent, revision, space?)` | Verschieben unter eine Seite oder auf die oberste Ebene eines Space |
| `upload_attachment(page, name, text?, base64?, type?)` | Anhang anlegen: Text als UTF-8 oder Binärdaten als Base64, Medientyp optional (sonst aus der Endung); dieselben Größen- und Namensprüfungen wie im Browser (R65) |
| `delete_attachment(id)` | Anhang entfernen |
| `create_template(name, content, space?, labels?, format?)`, `update_template(id, name?, content?, labels?, format?)`, `delete_template(id)` | Seitenvorlagen eines Space verwalten, nur für Space-Verwalter (Roadmap 1.3); ausgelassene Felder bleiben, `labels` ersetzt die ganze Liste; die Prompts `template_<id>` folgen sofort |

Inhalte sind standardmäßig Markdown: Beim Lesen wird das gespeicherte HTML
in Markdown umgewandelt (flexmark), beim Schreiben Markdown in HTML; mit
`format=html` geht beides unverändert durch. Der Sanitizer entfernt Skripte
und Stile beim Speichern. Fehlermeldungen an den Assistenten sind feste Texte
(„You may not edit this page.", „The page has changed meanwhile…"); technische
Ursachen stehen nur im Serverlog. Die Rechte- und Space-Verwaltung und das
Anlegen von Vorlagen gibt es bewusst nicht über MCP. `get_page` nennt
`published` und `hasWorkingCopy`; das Verwerfen einer Arbeitskopie bleibt
der Oberfläche und der Client-API vorbehalten.

## Resources und Prompts

- **Resources** hängen Clients als Kontext an, ohne ein Tool aufzurufen:
  `knowledgeroot://page/{id}` liefert die Seite als Markdown mit Space,
  Pfad, Labels, Änderung, Link und Revision; `knowledgeroot://space/{id}`
  eine Übersicht des Space mit seinen Hauptseiten. Beide gehorchen den
  Leserechten wie die Tools.
- **Prompts** sind Vorlagen, die Clients dem Benutzer anbieten:
  `summarize_space(space)`, `find_stale_pages(space?, months?)` und
  `draft_page(topic, parent?)`. Sie beschreiben dem Assistenten, welche
  Tools er in welcher Reihenfolge nutzt; Änderungen verlangen sie erst nach
  Rückfrage beim Benutzer. Dazu kommt je Seitenvorlage ein Prompt
  `template_<id>(parent?, details?)` mit dem Vorlagennamen als Titel (R65):
  Er lässt den Assistenten die Vorlage mit `list_templates` lesen, mit den
  genannten Angaben ausfüllen, das Ergebnis zeigen und erst nach Freigabe
  `create_page(template=…)` aufrufen. Die Prompts werden beim Start und bei
  jeder Änderung einer Vorlage neu registriert (`McpTemplatePrompts`); die
  Liste ist für alle Benutzer gleich, der Abruf prüft das Leserecht am Space.

## Audit und Grenzen

Jeder Aufruf eines Tools, einer Resource oder eines Prompts landet in
`mcp_audit`: Zeitpunkt, Benutzer, verbundener Client, Name, eine Kurzform
der Parameter (Texte gekürzt, Seiteninhalte nur als Länge), Ergebnis
(`ok`, `denied`, `limited`, `error`, `failed`), die Meldung an den
Assistenten, Dauer und Absenderadresse. Administratoren sehen unter
Admin → MCP alle verbundenen Assistenten aller Benutzer (mit Trennen) und
das Protokoll, filterbar nach Login und seitenweise; Einträge werden nach
90 Tagen gelöscht. Je Benutzer sind 240 Aufrufe pro Minute erlaubt, darüber
bekommt der Assistent eine Bitte zu warten.

## Ablauf und Absicherung

- **Discovery:** `/.well-known/oauth-protected-resource/mcp` (RFC 9728) nennt
  den Autorisierungsserver (dieselbe Origin) und die Scopes;
  `/.well-known/oauth-authorization-server` (RFC 8414) nennt die Endpunkte
  `/oauth2/authorize`, `/oauth2/token`, `/oauth2/register`, `/oauth2/jwks`
  und `/oauth2/revoke`. Ein Aufruf von `/mcp` ohne Token antwortet `401` mit
  `WWW-Authenticate: Bearer resource_metadata="…"`.
- **Registrierung (RFC 7591):** Assistenten registrieren sich selbst unter
  `/oauth2/register` als öffentliche Clients ohne Secret. Rückkehr-URIs
  müssen `https` zu einem freigegebenen Host oder `http(s)` zu `localhost`
  sein; alle Clients erhalten dieselben Scopes, Zustimmungspflicht und
  Token-Laufzeiten. Ein mitgeschicktes `scope` (claude.ai sendet die
  `scopes_supported`) wird ignoriert statt abgelehnt; welche Scopes gelten,
  entscheidet die Zustimmungsseite. Die Metadaten nennen nur, was angenommen
  wird: `token_endpoint_auth_methods_supported` und
  `revocation_endpoint_auth_methods_supported` sind `["none"]`,
  `grant_types_supported` `authorization_code` und `refresh_token`. Clients
  wie claude.ai wählen ihre Methode aus dieser Liste; standen dort die
  Secret-Verfahren, registrierten sie sich als vertraulicher Client und wurden
  abgelehnt.
- **Protokoll:** Assistenten zeigen den Grund einer Ablehnung meist nicht
  an, deshalb schreibt `McpOAuthLogFilter` je Schritt eine Zeile ins Log,
  INFO bei Erfolg und WARN mit Grund und Absender (IP, User-Agent):
  `MCP client registered` bzw. `MCP client registration refused` (mit
  Client-Name, Rückkehr-URIs und `token_endpoint_auth_method`),
  `MCP authorization granted`/`refused` (mit Benutzer), `MCP token issued`
  bzw. `MCP token request refused`, `MCP token revoked` und
  `MCP access token rejected` für `/mcp`-Aufrufe mit ungültigem Token.
  Erneuerungen per Refresh-Token stehen nur auf DEBUG. Codes, Tokens und
  PKCE-Verifier werden nie geloggt.
- **Anmeldung:** Authorization Code mit PKCE (S256) über den normalen
  Formular-Login einschließlich zweitem Faktor; `/login/success` führt den
  OAuth-Ablauf fort. Zustimmungsseite `/oauth2/consent`.
- **Tokens:** Access-Tokens sind RS256-signierte JWTs mit 15 Minuten
  Laufzeit, Subjekt ist die Benutzer-ID, Zielgruppe `https://<host>/mcp`,
  Aussteller die Origin. Refresh-Tokens laufen 7 Tage und rotieren bei jeder
  Verwendung; ein zweiter Gebrauch wird abgelehnt. Öffentliche
  Clients erneuern und widerrufen (`/oauth2/revoke`) mit ihrer Client-ID
  allein; das Token selbst ist das Geheimnis. Die Signaturschlüssel
  liegen in `oauth2_signing_key`, der private Teil mit `KR_MASTER_KEY`
  verschlüsselt, damit alle Instanzen dieselben Schlüssel nutzen.
- **Prüfung je Aufruf:** Signatur, Laufzeit, Aussteller und Zielgruppe,
  dann das Konto (aktiv, nicht Gast) und die Passwortmarke im Token; weicht
  sie ab, sind Access- und Refresh-Token ungültig.
- **Zustand:** `/mcp` arbeitet zustandslos (Streamable HTTP ohne
  Sitzungen), ohne Cookies und ohne CSRF; mehrere Instanzen hinter einem
  Load-Balancer brauchen keine Sticky Sessions. Tool-Aufrufe laufen im
  Request-Thread mit dem Security-Kontext des Tokens.
- **CORS:** Assistenten, die im Browser laufen, rufen Metadaten,
  Registrierung, Token, JWKS, Widerruf und `/mcp` von fremder Origin auf.
  Die Preflights (`OPTIONS`) beantwortet der CORS-Filter der jeweiligen
  Kette mit `200`; bis 1.2.2 landeten die Preflights auf den Endpunkten des
  Autorisierungsservers in der Web-Kette und wurden zu `/login`
  umgeleitet. Cookies sind nicht beteiligt.
- **Aufräumen:** Stündlich werden Autorisierungen gelöscht, deren Tokens
  seit einem Tag abgelaufen sind, und Registrierungen ohne Autorisierung,
  die älter als eine Woche sind.

Tabellen: `oauth2_registered_client`, `oauth2_authorization`,
`oauth2_authorization_consent`, `oauth2_signing_key` (Changeset `1.0.17-mcp`).
Einstellungen: `mcp.enabled`, `mcp.redirect-hosts` in `app_setting`.

## Prüfung

`McpFeaturesIntegrationTest` deckt die Inhaltswerkzeuge ab: Markdown hin und
zurück, Labels, Favoriten, Baum, letzte Änderungen, Suchfilter, Verlauf mit
Version und Vergleich, Anhänge (Text und Binärdatei lesen, Hochladen als Text
und Base64 mit Fehlerfällen), Vorlagen (Liste, Seite aus Vorlage, Prompt je
Vorlage samt Entfernen), Kommentar löschen,
Verschieben, Löschen und Wiederherstellen, Resources, Prompts, die
Audit-Zeilen und die Admin-Seite mit Trennen durch den Administrator.
`McpIntegrationTest` läuft gegen einen echten Port mit MariaDB: Server aus
(404), Einschalten und Validierung der Host-Liste, Metadata-Dokumente und
`WWW-Authenticate`, Registrierung (fremder Host und vertrauliche Clients
abgelehnt, `localhost` und freigegebener Host angenommen), der vollständige
Ablauf über Login und Zustimmung, Leser (lesen ja, schreiben nein),
Außenstehender (Seite unsichtbar), Bearbeiter mit Schreibrecht (Anlegen mit
Sanitizer, Revisionskonflikt, Speichern, Kommentar, Unterseiten), Refresh mit
Rotation, Profilanzeige und Trennen, Passwortwechsel (401 und
`invalid_grant`), Ausschalten. `McpSettingsTest` deckt die Rückkehr-Allow-List
ab. Alle Aufrufe im Test nutzen den MCP-Java-SDK-Client wie echte Assistenten.
