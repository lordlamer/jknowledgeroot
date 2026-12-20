# Funktionsumfang für 1.0

Knowledgeroot soll interne Teams und öffentliche Wissensbestände bedienen. Der
Einstieg ist eher klein; größere Bestände bleiben ein Ziel für Lastprüfung und
schrittweise Begrenzung weiterer Listen. Eine Kapazitätszusage folgt daraus nicht.

## Passwort im Profil ändern

**Profile → Change password** verlangt das aktuelle Passwort, ein neues Passwort
mit 16–128 Zeichen und dessen Wiederholung. Ein gültiges älteres Passwort darf
bei der Bestätigung weiterhin kürzer sein. Leerzeichen bleiben bedeutungstragend.

Die Änderung betrifft ausschließlich das angemeldete Konto und erfordert CSRF-Schutz
sowie erneute Passwortprüfung. Fehlversuche verwenden separate Konten-/Quelladressen-
Schlüssel mit den konfigurierten Loginquoten. Gleichzeitige Passwortänderungen werden
nicht überschrieben. Fehlerformulare enthalten keine zurückgeschriebenen Passwörter.
Nach Erfolg endet die aktuelle Sitzung; andere Sitzungen verlieren durch die
Credential-Prüfung beim nächsten Request ihre Anmeldung. Die erneute Anmeldung
erfordert das neue Passwort. Grundlage: [OWASP zu Passwortänderungen](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html#change-password-feature).

Auf schmalen Bildschirmen öffnet der Navigationsknopf die Seitenleiste über dem
Inhalt. Escape schließt sie wieder; Formularfelder bleiben in der sichtbaren Breite.

**Passwort vergessen per E-Mail** ist optional verfügbar. Zuerst die Mailadresse
im Profil speichern und über **Confirm email for password recovery** unter Angabe
des aktuellen Passworts einen Bestätigungslink anfordern. Erst nach Bestätigung
kann **Forgot password?** auf der Anmeldeseite einen Reset-Link senden.
Bestehende Mailadressen werden nicht automatisch als bestätigt übernommen.
Administratoren können weiterhin im Benutzerformular ein neues Passwort setzen.
Konfiguration, Ablauf und Grenzen stehen in [account-recovery.md](account-recovery.md).

## Seiten verschieben

Angemeldete Bearbeiter wählen **More → Move page**. Die Zielauswahl lässt sich über
Ebenen durchsuchen oder nach einem Begriff filtern; pro Fenster werden höchstens 50 Ziele
angezeigt. **Move here** verschiebt die Seite samt Unterseiten. IDs, Links,
Kommentare, Labels und Anhänge bleiben bestehen.

Verschieben erfordert aktuelle Bearbeitungsrechte auf der Ausgangsseite und der
Zielseite, unter der sie eingeordnet wird. Direkte, geerbte und Gruppenrechte
zählen; bloßes Leserecht am Ziel reicht nicht. Gäste können nicht verschieben.
Die Auswahl zeigt nur lesbare Seiten. Lesbare Vorfahren können zum Erreichen
bearbeitbarer Unterseiten durchlaufen werden. Beim Absenden werden die Rechte
erneut geprüft. Administratoren behalten ihre bisherigen Möglichkeiten.

Verschieben kann vererbte Freigaben verändern. Lokale Freigaben bleiben erhalten.
Vererbende Seiten übernehmen die Rechte der neuen Elternseite; Unterseiten behalten
ihren Vererbungsmodus.
Beim Verschieben auf die oberste Ebene werden bisherige wirksame Freigaben als
lokale Rechte übernommen. Diese oberste Ebene steht angemeldeten Bearbeitern
wie beim Anlegen einer Hauptseite offen. Die Zielauswahl erläutert die Auswirkungen.

Selbstbezüge, Ziele im eigenen Unterbaum sowie gelöschte oder fehlende Zielvorfahren
werden abgelehnt. Der bisherige Seitenstand wird in der Historie gesichert.
Bereits geöffnete Bearbeitungsformulare der Seite und aller Unterseiten werden
durch neue Revisionen ungültig. Eine gemeinsame Datenbanksperre verhindert
Kreisbezüge durch parallele Verschiebungen. Normale Inhaltsänderungen verwenden
weiterhin ihre bisherigen Zeilensperren.

Migration `1.0.12-page-moves` ergänzt eine Sperrtabelle mit einer Zeile. Die
[Upgrade-/Rollbackregeln](recovery.md) gelten weiterhin. Ein Inhalts-Restore aus
der Historie verschiebt die Seite nicht zurück; der alte Elternverweis bleibt
im Snapshot erhalten.

## Seiten verlinken, Rückverweise und Papierkorb

**Seiten verlinken:** Im Editor öffnet `[[` eine Liste passender Seiten (Titel,
die mit dem Getippten beginnen, zuerst; nur Seiten, die man lesen darf, aus allen
Spaces mit Space und Pfad). Pfeiltasten wählen, Enter oder Tab fügt einen Link
mit dem Seitentitel ein, Escape schließt die Liste. Der Button „Seite verlinken"
sucht ebenso; der Link-Button nimmt eine Adresse oder schlägt Seiten vor, sobald
man statt einer Adresse einen Titel tippt. Ohne markierten Text wird der
Seitentitel als Linktext eingefügt, mit Markierung wird sie zum Link. Links
zeigen auf die Seiten-ID (`/ui/page/{id}`) und bleiben beim Umbenennen und
Verschieben gültig.

**Umbenennen:** Ist der Text eines Links ein früherer Titel der Zielseite, zeigt
die Seitenansicht den aktuellen Titel; eigene Linktexte bleiben, der gespeicherte
Inhalt wird nicht geändert. Titel von Seiten, die der Betrachter nicht lesen darf,
werden nie gezeigt. Links auf Seiten, die es nicht mehr gibt oder die im
Papierkorb liegen, sind durchgestrichen.

**Verlinkt von:** Die rechte Spalte der Seitenansicht nennt die Seiten, die auf
die Seite verlinken (höchstens 50, nur lesbare). Grundlage ist ein Linkindex, den
jedes Speichern, Veröffentlichen, Wiederherstellen, Verschieben und Importieren
pflegt; ein Nachlauf jede Minute indexiert Seiten, die vor dem Update bestanden
oder anders geschrieben wurden. Absolute Links zählen mit, wenn sie auf die
öffentliche Adresse (`KR_PUBLIC_URL`) zeigen.

**Papierkorb:** Löschen nimmt eine Seite mit allen Unterseiten in den Papierkorb
ihres Space; dazu braucht man das Bearbeitungsrecht an jeder davon. Der
Papierkorb (Space-Übersicht → „Papierkorb") zeigt je Löschung die oberste Seite,
wer sie wann gelöscht hat, wie viele Unterseiten dazugehören und wann sie
endgültig gelöscht wird. Wiederherstellen (als Ganzes an den alten Ort) dürfen
Space-Administratoren, wer gelöscht hat und wer die Seite bearbeiten durfte:
bei geerbten Rechten, wer an ihrem Ort Seiten anlegen darf, bei eigenen Rechten,
wer darin das Bearbeitungsrecht hatte. Andere sehen den Eintrag nicht. Nach
`KR_TRASH_RETENTION` (Standard 30 Tage) entfernt ein stündlicher Lauf die
Seiten endgültig, mit Verlauf, Rechten, Labels, Kommentaren und Anhängen; die
gespeicherte Datei eines Anhangs verschwindet, sobald kein anderer Anhang sie
nutzt. Space-Administratoren können einen Eintrag auch sofort endgültig löschen.
Seiten, die vor diesem Update gelöscht wurden, liegen ab dem Update im
Papierkorb; ihre Frist beginnt mit dem Update. Administratoren können einzelne
Seiten weiter über den Verlauf wiederherstellen (Admin → Deleted pages).

## Diagramme mit draw.io

Auf der Bearbeiten-Seite einer bestehenden Seite öffnet der Button „Diagramm"
den draw.io-Editor im Vollbild. Ist ein Diagramm im Text ausgewählt, heißt der
Button „Diagramm bearbeiten" und öffnet dieses Diagramm; ein Doppelklick auf das
Diagramm tut dasselbe. In der Seitenansicht zeigt jedes Diagramm Benutzern mit
Bearbeitungsrecht beim Darüberfahren den Button „Diagramm bearbeiten": Er öffnet
die Bearbeiten-Seite und startet draw.io gleich mit diesem Diagramm. „Speichern und beenden"
speichert es als PNG-Anhang `*.drawio.png` der Seite (doppelte Auflösung, mit
dem eingebetteten draw.io-Modell) und fügt es als Bild ein; beim erneuten
Speichern wird der Inhalt desselben Anhangs ersetzt, Links darauf bleiben
gültig. Weil das Diagramm ein normales Bild ist, erscheint es in der
Seitenansicht, im PDF- und Word-Export und im ZIP-Export, und es gelten die
Rechte der Seite. Ältere Versionen der Seite zeigen das aktuelle Diagramm.

Der Editor wird im Einbettungsmodus von `KR_DRAWIO_URL` geladen (Standard
`https://embed.diagrams.net`); die Diagrammdaten gehen nur zwischen Browser und
Knowledgeroot hin und her. Wer keine fremden Dienste nutzen will, betreibt einen
eigenen draw.io-Server und nennt ihn dort, oder setzt die Variable leer, dann
fehlt der Button. Neue Seiten bekommen Diagramme nach dem ersten Speichern.
Über die Client-API: `POST /api/v1/pages/{id}/diagrams` und
`PUT /api/v1/files/{id}/diagram` ([client-api.md](client-api.md)).

## Diagramme mit Mermaid

Mermaid-Diagramme sind Text: ein Codeblock mit der Sprache `mermaid`. Im Editor
fügt der Button „Mermaid" einen solchen Block mit einem kleinen Beispiel ein; der
Block ist im Editor als „Mermaid" markiert. Über MCP und die Client-API schreibt
man ihn in Markdown als Codeblock mit `` ```mermaid ``, beim Lesen kommt er genauso zurück.
Die Seitenansicht zeichnet jeden Mermaid-Block als Diagramm; der Quelltext ist
darunter ausgeblendet und lässt sich mit „Quelltext anzeigen" einblenden. Kann
ein Block nicht gezeichnet werden, bleibt der Quelltext sichtbar, mit einer
kurzen Fehlermeldung darüber.

Gezeichnet wird im Browser mit der Mermaid-Bibliothek, die Knowledgeroot selbst
ausliefert (kein fremder Dienst). Sie wird nur auf Seiten mit Mermaid-Block
geladen. Mermaid läuft mit `securityLevel: strict`, das Ergebnis wird als Bild
(`<img>`) angezeigt, nie als eingebettetes SVG. Die ELK-Layout-Engine ist nicht
enthalten (Lizenz EPL-2.0/GPL-3.0); Diagramme verwenden das klassische
Dagre-Layout, ein Diagramm mit `layout: elk` meldet einen Fehler. Im PDF- und
Word-Export, in der Suche und im Markdown-Export erscheint der Quelltext.

## Alte Versionen ausdünnen

Jedes Veröffentlichen legt eine Version an. Damit der Verlauf nicht unbegrenzt
wächst, dünnt ein Job alle sechs Stunden alte Versionen aus: Versionen der
letzten 30 Tage bleiben alle (`KR_HISTORY_KEEP_ALL`), ältere werden auf die letzte
Version je Tag reduziert, nach einem Jahr (`KR_HISTORY_KEEP_DAILY`) auf die letzte
je Woche. Immer erhalten bleiben die neueste gespeicherte Version einer Seite,
jede Version mit einem anderen Titel als die vorige (frühere Titel braucht die
Anzeige von Linktexten nach dem Umbenennen) und der ganze Verlauf gelöschter
Seiten, den der Papierkorb mit der Seite entfernt. Mit den Versionen gehen ihre
erfassten Labels. Entfernte Versionen lassen sich nicht wiederherstellen;
`KR_HISTORY_KEEP_ALL=0` behält alle Versionen.

## Versionen vergleichen

**History → Compare with current** vergleicht einen gespeicherten Stand mit der
aktuellen Seite. Zwei gespeicherte Versionen lassen sich über die Auswahlfelder
vergleichen. **Select for comparison** merkt einen Ausgangsstand beim Weiterblättern;
**Compare with selected** wählt den zweiten Stand. Eindeutige Snapshot-IDs erlauben
auch die Auswahl alter Datensätze mit doppelten Versionsnummern.

Beide bereinigten Fassungen erscheinen samt Namen und Labels nebeneinander, auf
schmalen Bildschirmen untereinander. Gelöschter und hinzugefügter Name/Inhaltstext
werden markiert. Aufklappbare HTML-Unterschiede zeigen auch Formatierungs- und
Linkänderungen. Historisches HTML wird bereinigt; Differenztexte werden ausschließlich
HTML-escaped ausgegeben. Bei großen Änderungen erscheinen vollständige alte/neue
Blöcke, um Speicher- und Rechenaufwand zu begrenzen. Bei alten Versionen ohne
erfasste Labels bleibt deren Zustand ausdrücklich unbekannt.

Aktueller Seitenstand und Labels werden innerhalb derselben Lesetransaktion geladen.
Es gelten heutige Bearbeitungsrechte; gelöschte Seiten bleiben Administratoren
vorbehalten. Vergleichen ändert weder Inhalte noch Freigaben.

## Große Seitenbäume bedienen

Die Seitenleiste zeigt je Ebene zunächst bis zu 50 lesbare Seiten.
**Load more pages** ergänzt den nächsten Abschnitt in derselben Ebene;
bereits aufgeklappte Zweige bleiben bestehen. Die Reihenfolge bleibt nach
Seiten-ID sortiert. Beim Weiterladen werden die aktuellen Freigaben erneut
berücksichtigt. Die Fortsetzung verwendet die letzte angezeigte ID, damit
zwischenzeitlich gelöschte frühere Einträge keine weiteren Seiten überspringen.

Auf- und Zuklappen verändert nur den jeweiligen Zweig. Nachgeladene Abschnitte
und aufgeklappte Zweige werden in der Browsersitzung für ein Neuladen gemerkt;
bereits entzogene Rechte werden dadurch nicht umgangen. Die aktuelle Seite
wird auch in nachgeladenen Abschnitten markiert. Sterne bleiben bedienbar.
**Filter loaded pages** filtert die bereits geladenen Einträge; die globale
Suche durchsucht weiterhin den gesamten lesbaren Bestand.

Ein Request lädt nur Navigationsdaten (ID, Name, Revision und lesbaren
Elternverweis), keine Seiteninhalte oder Dateilisten. Die Datenbank wendet
die Sichtbarkeit vor der Begrenzung an. Die Einschränkungen und Messmethode
für große Bestände stehen in [load-testing.md](load-testing.md).

## Zweiter Faktor (Authenticator-App)

Benutzer richten unter **Profil → Two-factor authentication** einen Token für
eine Authenticator-App ein: QR-Code scannen oder Schlüssel manuell eingeben,
ersten Code bestätigen, die zehn Wiederherstellungscodes sicher ablegen. Sie
werden nur einmal angezeigt; jeder gilt einmal. Das Entfernen verlangt
Passwort und einen aktuellen Code.

Administratoren legen unter **Admin → Settings** die Policy fest:

| Policy | Wirkung |
| --- | --- |
| Off | Niemand wird nach einem Code gefragt; eingerichtete Tokens bleiben erhalten. |
| Optional | Wer einen Token hat, gibt nach dem Passwort einen Code ein; alle anderen melden sich nur mit Passwort an. |
| Required for administrators | Administratoren müssen beim nächsten Login einen Token einrichten; übrige Benutzer wie bei Optional. |
| Required for everyone | Alle müssen beim nächsten Login einen Token einrichten. |

Solange die Policy einen Token für das Konto verlangt, kann der Benutzer ihn
nicht selbst entfernen. Bei verlorenem Telefon setzt ein Administrator den
Token in der Benutzerverwaltung zurück; der Benutzer richtet danach einen
neuen ein. Fünf falsche Codes beenden die Sitzung, die Anmeldung beginnt von
vorn. Technische Details in [authentication.md](authentication.md#zweiter-faktor-totp).

## KI-Assistenten über MCP

Administratoren schalten unter Admin → Settings den MCP-Server ein. Danach
verbinden Benutzer Assistenten wie Claude mit `https://<host>/mcp`: Der
Assistent registriert sich selbst, der Benutzer meldet sich wie gewohnt an
(auch mit zweitem Faktor) und entscheidet auf der Zustimmungsseite, ob der
Assistent nur lesen oder auch Seiten anlegen, bearbeiten und kommentieren
darf. Der Assistent sieht genau die Spaces und Seiten, die der Benutzer sehen
darf, und schreibt in dessen Namen mit Revisionsprüfung; dazu gehören Baum,
Suche mit Filtern, Labels, Favoriten, Kommentare, Anhänge lesen und hochladen,
Vorlagen, Verlauf mit Vergleich, Verschieben, Löschen und Wiederherstellen. Administratoren sehen
unter Admin → MCP jeden Aufruf mit Benutzer, Assistent, Parametern und
Ergebnis und können Verbindungen trennen. Im Profil stehen die
verbundenen Assistenten mit Zugriff und Gültigkeit; dort lassen sie sich
trennen. Ein Passwortwechsel trennt alle. Administratoren pflegen die Liste
der Hosts, zu denen Assistenten nach der Anmeldung zurückkehren dürfen;
Assistenten auf dem eigenen Rechner sind immer erlaubt. Einzelheiten in
[mcp.md](mcp.md).

## Sprache der Oberfläche

Im Profil wählt jeder Benutzer unter **Language** eine Sprache oder
„Automatisch"; Administratoren setzen sie beim Anlegen oder Bearbeiten eines
Benutzers. „Automatisch" folgt der Browsersprache, ohne passende Sprache gilt
Englisch. Angeboten werden Englisch, Deutsch, Französisch, Spanisch,
Italienisch und Niederländisch. Die Sprache gilt für Menüs, Formulare,
Meldungen, Datumsformate und die Wiederherstellungs-Mails, nicht für
Seiteninhalte. Nach dem Speichern lädt die Seite in der neuen Sprache. Gäste
und die Anmeldeseite folgen der Browsersprache. Einzelheiten und wie man eine
Sprache ergänzt in [translations.md](translations.md).

## Spaces

Ein Space ist ein Container um einen eigenen Seitenbaum, vergleichbar mit
Confluence. Unter **Spaces** im Menü sehen Benutzer alle Spaces, die sie
betreten dürfen; Gäste sehen öffentliche Spaces. Jeder Space hat einen festen
Schlüssel (2–16 Großbuchstaben oder Ziffern), einen Namen, eine Beschreibung
und eine Homepage, die beim Wechsel in den Space geöffnet wird.

Die Seitenleiste zeigt immer genau einen Space: Der Umschalter in der
Kopfzeile neben dem Logo zeigt Schlüssel und Namen des aktuellen Space und
öffnet ein Menü mit allen betretbaren Spaces (Schlüssel, Name, Beschreibung,
Häkchen am aktuellen, Kennzeichen „archived") sowie den Einträgen „All
spaces" und „New space". Der Wechsel öffnet die Homepage des Space, ohne
Homepage die Space-Übersicht mit den Hauptseiten. Der Space-Name über dem
Baum führt zur Übersicht. Das Öffnen einer Seite, etwa aus der Suche oder
über einen Link, wechselt Seitenleiste und Umschalter in den Space der
Seite; der zuletzt gewählte Space bleibt in der Sitzung.
Auch die Favoriten in der Seitenleiste folgen dem gezeigten Space: Sterne an
Seiten anderer Spaces bleiben erhalten und erscheinen nach dem Wechsel
dorthin. Der Breadcrumb einer Seite beginnt mit ihrem Space. „Neue Seite" im
Baum legt eine Hauptseite im gezeigten Space an. Die Suche durchsucht alle
Spaces, die man betreten darf, und lässt sich auf einen Space einschränken;
die Treffer nennen den Space-Schlüssel.

- **Rechte am Space:** Lesen (betreten und lesen, was die Seitenrechte
  erlauben), Bearbeiten (zusätzlich Hauptseiten anlegen), Verwalten
  (zusätzlich Einstellungen, Freigaben, Archivierung). Freigaben gibt es für
  Benutzer, Gruppen, Gäste und alle angemeldeten Benutzer. Ohne Recht am Space
  ist keine seiner Seiten erreichbar; die Seitenrechte gelten innerhalb wie
  gewohnt.
- **Hauptseiten** übernehmen die Rechte ihres Space, solange ein Administrator
  sie nicht auf eigene Freigaben umstellt.
- **Anlegen:** Administratoren immer; andere Benutzer, wenn sie unter
  Admin → Permissions das Recht „Create spaces" erhalten haben. Wer einen Space
  anlegt, verwaltet ihn und bekommt automatisch eine Homepage.
- **Einstellungen:** Space-Verwalter ändern unter Spaces → Settings Name,
  Beschreibung, Homepage und Freigaben und archivieren den Space. Archivierte
  Spaces sind schreibgeschützt und nur für Verwalter und Administratoren
  sichtbar; der letzte aktive Space kann nicht archiviert werden.
- **Verschieben** einer Seite unter eine Seite eines anderen Space nimmt ihren
  Teilbaum mit in diesen Space. Im Verschieben-Dialog lässt sich auch die
  oberste Ebene eines anderen Space als Ziel wählen; dafür braucht man dort
  das Recht, Hauptseiten anzulegen.

Die Migration legt den Space „Knowledgeroot" (`KR`) an, der alle bisherigen
Seiten enthält; Gäste dürfen ihn lesen, angemeldete Benutzer dort Hauptseiten
anlegen. Die Client-API bietet Spaces unter `/api/v1/spaces` und nimmt
`space` bei Baum, Suche, Seitenanlage und Verschieben an
([client-api.md](client-api.md)). Regeln im Detail in
[access-control.md](access-control.md#spaces).

## Seitenvorlagen

Space-Verwalter legen unter Spaces → Settings → „Page templates" Vorlagen
für ihren Space an: ein Name, ein Inhalt im gewohnten Editor und Labels. Die
Vorlage ist keine Seite; sie hat keinen Verlauf, keine Freigaben, keine
Kommentare oder Anhänge und erscheint weder im Baum noch in der Suche. Je
Space sind bis zu 100 Vorlagen möglich, der Name ist je Space eindeutig.

„Neue Seite" zeigt in einem Space mit Vorlagen oben eine Auswahl „Template"
mit „Blank page" und den Vorlagen des Space; für Unterseiten zählt der Space
der Elternseite. Die Auswahl lädt das Formular neu: Inhalt und Labels kommen
aus der Vorlage, ein bereits eingegebener Name bleibt stehen, sonst wird der
Vorlagenname zum Seitennamen. Danach bearbeitet man die Seite wie jede andere;
die Vorlage selbst ändert sich nicht. Vorlagen anderer Spaces werden
abgelehnt.

Die Client-API liefert die Vorlagen eines Space unter
`GET /api/v1/spaces/{id}/templates` und nimmt bei `POST /api/v1/pages` eine
`template`-ID an, die Name, Inhalt und Labels vorbelegt, soweit die Anfrage
sie nicht nennt ([client-api.md](client-api.md)); Space-Verwalter legen dort
Vorlagen auch an, ändern und löschen sie. Über MCP listet
`list_templates` die Vorlagen, `create_template`, `update_template` und
`delete_template` verwalten sie (nur Space-Verwalter), `create_page` nimmt `template` an, und für jede
Vorlage gibt es einen Prompt `template_<id>`, der dem Assistenten den Weg
von der Vorlage zur fertigen Seite beschreibt ([mcp.md](mcp.md)). Assistenten
laden außerdem mit `upload_attachment` Anhänge hoch, mit denselben Grenzen
und Rechten wie der Browser.

## Suche

Die Suche in der Kopfzeile durchsucht Titel, Inhalt, Labels und den Text von
Anhängen (Text, Markdown, CSV, JSON, XML, HTML, PDF) aller Seiten, die man
lesen darf, wahlweise auf einen Space begrenzt. Jedes Wort des Suchbegriffs
muss vorkommen, auch als Wortanfang; Groß- und Kleinschreibung spielt keine
Rolle. Die besten Treffer stehen oben: zuerst Seiten mit dem Begriff im Titel,
dann mit passendem Label, dann mit dem Begriff im Inhalt, zuletzt Seiten, bei
denen nur ein Anhang passt; innerhalb einer Stufe die zuletzt geänderte zuerst. Solche Treffer zeigen den Dateinamen und einen
Auszug aus dem Anhang. Bei sehr kurzen Wörtern oder Wortteilen greift die
Teilzeichenfolgensuche. Einzelheiten und Grenzen in
[search-and-validation.md](search-and-validation.md#seitenlisten-und-suche).

## Seiten exportieren

Jede Seite lässt sich über das Drei-Punkte-Menü der Seitenansicht (Abschnitt
„Exportieren als") als PDF, Word-Dokument oder Markdown speichern; das Menü
sehen alle Betrachter, die Bearbeitungseinträge darin nur Bearbeiter. Wer die
Seite lesen darf, darf sie auch exportieren, Gäste eingeschlossen. Der Export enthält Titel,
Space, Pfad im Seitenbaum, Labels, Ersteller und letzten Bearbeiter mit Datum
sowie den Inhalt mit Überschriften, Listen, Tabellen, Code, Zitaten, Links,
Ausrichtung und Textfarbe. Bilder, die als Anhang in dieser Installation
liegen, werden in PDF und Word eingebettet, sofern man die Seite des Anhangs
lesen darf; andere Bilder stehen dort als Hinweis „[Bild nicht enthalten: …]",
im Markdown bleibt ihre Adresse erhalten. Kommentare, die Anhangsliste und
Unterseiten gehören nicht zu diesem Export; für ganze Spaces und Seitenbäume
gibt es den ZIP-Export (siehe [Spaces und Seitenbäume exportieren und importieren](#spaces-und-seitenbäume-exportieren-und-importieren)).

Das PDF entsteht auf dem Server ohne Browser, im Format A4 mit eingebetteter
Schrift (Liberation Sans und Mono) und Seitenzahlen. Das Word-Dokument
(`.docx`) nutzt die Formatvorlagen Titel und Überschrift 1 bis 4, echte
Nummerierungen und Tabellen und öffnet auch in LibreOffice Writer. Markdown
entspricht der Darstellung, die MCP-Assistenten bekommen. Über die Client-API
liefert `GET /api/v1/pages/{id}/export?format=pdf` (oder `docx`,
`markdown`) dieselben Dateien ([client-api.md](client-api.md)).

Grenzen: Eine nie veröffentlichte Seite exportiert für Bearbeiter die
Arbeitskopie, wie die Seitenansicht sie zeigt. Bilder aus dem Internet werden
nicht nachgeladen. Höchstens 50 Bilder je Export, je bis 10 MB, in den
Formaten PNG, JPEG, GIF und BMP.

## Spaces und Seitenbäume exportieren und importieren

Ein ganzer Space (Schaltfläche „Exportieren“ in der Space-Übersicht) oder eine
Seite mit allen Unterseiten (Drei-Punkte-Menü, „Mit Unterseiten (ZIP)“) lässt
sich als ZIP-Archiv herunterladen (R67). Es enthält alle Seiten, die man lesen
darf, und nur solche, deren Elternseiten man ebenfalls lesen darf, wie im
Seitenbaum. Aufbau des Archivs:

```
knowledgeroot-export.json        Beschreibung: Format, Version, Seiten in Baumreihenfolge
index.html                       Inhaltsverzeichnis
pages/{id}/page.html             die Seite als eigenständiges HTML-Dokument
pages/{id}/page.md               die Seite als Markdown
pages/{id}/files/{fileId}-{name} ihre Anhänge
```

Links auf exportierte Seiten und Anhänge werden relativ, so dass sich das
entpackte Archiv im Browser lesen lässt; Links auf Seiten außerhalb des Exports
bleiben unverändert. Die Beschreibung nennt je Seite Name, Elternseite, Labels,
Ersteller und letzten Bearbeiter mit Datum und die Anhänge (Name, Typ, Größe,
SHA-256). Exportiert ein Administrator, enthält sie auch die Seitenrechte, mit
Benutzern über ihren Login und Gruppen über ihren Namen. Ein nie
veröffentlichter Entwurf wird mit seiner Arbeitskopie exportiert.

Importieren lässt sich unter einer Seite (Drei-Punkte-Menü, „Unter dieser Seite
importieren“) oder auf oberster Ebene eines Space (Schaltfläche „Importieren“ in
der Space-Übersicht); dafür braucht man das Bearbeitungsrecht am Zielort. Ein
Export-Archiv legt alle Seiten mit Labels und Anhängen neu an und stellt die
Links zwischen ihnen auf die neuen Seiten um. Seitenrechte werden nur übernommen,
wenn ein Administrator importiert, und nur für Benutzer und Gruppen, die es am
Zielort gibt; sonst erben die Seiten die Rechte ihres neuen Orts. Was nicht
übernommen werden konnte, zeigt die Import-Seite als Hinweis. Eine einzelne
Markdown- oder HTML-Datei wird zu einer Seite; eine Überschrift „# Titel“ am
Anfang beziehungsweise der Dokumenttitel wird zum Seitennamen. Inhalte werden
wie beim Speichern bereinigt.

Der Import läuft in einer Transaktion: Entweder entstehen alle Seiten oder
keine. Archive mit Pfaden außerhalb des Archivs, fehlenden Teilen oder einer
unbekannten Formatversion werden abgelehnt, bevor eine Seite entsteht.
Importierte Seiten benachrichtigen keine Beobachter und haben noch keinen
Versionsverlauf.

Grenzen: höchstens 5000 Seiten je Export und Import, Importdateien bis 500 MB,
Archive bis 20.000 Einträge (einstellbar, siehe [storage.md](storage.md)); jeder
Anhang unterliegt der normalen Upload-Grenze. Kommentare und der
Versionsverlauf gehören nicht zum Export. Seiten werden neu angelegt, nie
überschrieben. Über die Client-API: `GET /api/v1/spaces/{id}/export`,
`GET /api/v1/pages/{id}/export-tree` und `POST /api/v1/import`
([client-api.md](client-api.md)).

## Seiten beobachten und Benachrichtigungen

Angemeldete Benutzer beobachten eine Seite mit „Watch“ im Seitenkopf oder
einen ganzen Space mit „Watch space“ in der Space-Übersicht. Beobachter
erfahren, wenn dort eine neue Version veröffentlicht (auch durch Wiederherstellen
einer älteren Version), ein Kommentar geschrieben, eine Seite verschoben, in den
Papierkorb gelegt oder aus ihm wiederhergestellt wird; wer eine Seite beobachtet,
sieht nur diese Seite, wer einen Space beobachtet, alle Seiten darin. Beim Löschen
erfahren es auch die Beobachter der Unterseiten, die mit in den Papierkorb gehen;
der Eintrag nennt die Zahl der Unterseiten und hat keinen Link, weil die Seite
für Leser nicht mehr erreichbar ist. Eine Erwähnung
`@login` in einem Kommentar erreicht die genannte Person auch ohne
Beobachtung. Der Auslöser selbst wird nie benachrichtigt, und wer die Seite
nicht lesen darf, erfährt nichts von ihr.

Beim Tippen von `@` im Kommentarfeld schlägt Knowledgeroot passende Benutzer
vor, gesucht nach Login und Namen (nicht nach der Mailadresse). Angeboten
werden nur aktive Konten, die die Seite lesen dürfen, ohne einen selbst, höchstens
acht auf einmal. Pfeiltasten wählen, Enter oder Tab übernimmt `@login`, Escape
schließt die Liste; ein Klick auf einen Vorschlag geht auch. Die Vorschläge
fragt die Oberfläche unter `/ui/page/{id}/mention-suggestions?q=` ab, nur für
angemeldete Leser der Seite.

Auch im Seiteneditor öffnet `@` dieselben Vorschläge (bei einer neuen Unterseite
die Leser der Elternseite). Die gewählte Person steht dann als hervorgehobene
Erwähnung im Text und wird als Ganzes gelöscht; gespeichert wird sie als
`<span class="kr-mention" data-mention="login">@login</span>`, so kann auch die
Client-API Erwähnungen schreiben; als Markdown (MCP, Markdown-Export) wird daraus
einfacher Text `@login`, der beim Zurückschreiben keine Erwähnung mehr ist. Beim Veröffentlichen erfahren nur
neu erwähnte Personen davon (Art `page-mention`, mit dem Absatz der
Erwähnung): wer schon in der vorigen Version erwähnt war, wird nicht erneut
benachrichtigt, und `@` als einfacher Text, etwa in Codeblöcken, zählt nicht. Es
gelten dieselben Regeln wie in Kommentaren: Leserecht, eigene Erwähnungen
zählen nicht, die Einstellung „Erwähnungen“ im Profil. In Kommentaren ist
`@login` ebenfalls hervorgehoben.

Jede Benachrichtigung landet im Verlauf unter der Glocke in der Kopfzeile;
die Zahl daran nennt die ungelesenen Einträge, das Öffnen der Seite
„Notifications“ markiert sie als gelesen. Dort stehen auch die beobachteten
Seiten und Spaces mit „Stop watching“. Einträge werden nach 90 Tagen
gelöscht.

Mails steuert jeder Benutzer im Profil unter „Notifications“: sofort eine Mail
je Ereignis (Standard), eine stündliche oder tägliche Zusammenfassung oder gar
keine Mail; Erwähnungen lassen sich dort abschalten. Mails gibt es nur, wenn
der Administrator sie mit `KR_NOTIFICATIONS_ENABLED=true` eingeschaltet hat
(dazu `KR_PUBLIC_URL`, `KR_MAIL_FROM` und SMTP wie beim Passwortreset); der
Verlauf füllt sich auch ohne Mails. Jede Mail ist in der Sprache des Empfängers
verfasst, nennt den Link zur Seite und den Weg zu den Einstellungen.

Der Versand läuft über die dauerhafte Mailwarteschlange in der Datenbank
(Admin → Mail): Fehlversuche werden mit wachsendem Abstand wiederholt, nach
acht Versuchen wartet die Mail auf einen Administrator, der sie erneut
anstößt oder löscht; gesendete Mails bleiben 30 Tage sichtbar
([monitoring.md](monitoring.md#mailwarteschlange)). Die Client-API bietet
Beobachten, Verlauf und Einstellung unter `/api/v1`
([client-api.md](client-api.md)).

## Arbeitskopie, Entwürfe und automatisches Speichern

Seit R62 hat jede Seite neben der veröffentlichten Version eine
**Arbeitskopie**. Der Editor speichert zwei Sekunden nach der letzten
Eingabe automatisch in diese Arbeitskopie; die Statuszeile über dem Formular
zeigt „Saved at …" oder eine Fehlermeldung, bei der die Eingaben im Editor
bleiben. Leser sehen weiterhin die veröffentlichte Version. **Publish
changes** übernimmt das Formular als neue Version in die Historie und
entfernt die Arbeitskopie; die Historie wächst nur je Veröffentlichung.

- **Eine Arbeitskopie je Seite:** Alle Benutzer mit Schreibrecht sehen sie.
  Wer die Seite bearbeitet, startet mit der Arbeitskopie; die Seitenansicht
  zeigt Bearbeitern „Unpublished changes saved … by …" mit den Knöpfen
  **Publish**, **Continue editing** und **Discard working copy**.
  Verwerfen setzt den Editor auf die veröffentlichte Seite zurück.
- **Veraltete Arbeitskopie:** Jede Arbeitskopie merkt sich die Revision, bei
  der sie begann. Hat seither jemand anderes veröffentlicht, warnt Editor und
  Seitenansicht; Veröffentlichen aus dem alten Formular wird wie bisher mit
  409 abgelehnt, die Arbeitskopie bleibt zum Vergleichen erhalten.
- **Entwürfe:** **Save as draft** beim Anlegen erzeugt eine Seite ohne
  veröffentlichte Version. Sie erscheint nur für Benutzer mit Schreibrecht in
  Seitenleiste, Suche, Client-API und MCP, dort mit der Kennzeichnung
  „Draft"; Leser, Gäste und Links von außen erhalten 403. **Publish**
  veröffentlicht den Entwurf beziehungsweise seine Arbeitskopie; eine
  veröffentlichte Seite wird nicht wieder zum Entwurf.
- **Client-API und MCP:** `PUT /api/v1/pages/{id}` veröffentlicht wie bisher
  und verwirft die Arbeitskopie; `GET/PUT/DELETE /api/v1/pages/{id}/draft`
  und `POST /api/v1/pages/{id}/publish` bedienen die Arbeitskopie,
  `published: false` beim Anlegen erzeugt einen Entwurf. Das MCP-Tool
  `update_page` schreibt in die Arbeitskopie und veröffentlicht nur mit
  `publish=true`; `publish_page` veröffentlicht, `create_page` kennt
  `draft=true`.

Grenzen: Die Arbeitskopie fasst wie der Seiteninhalt bis zu 64 KB. Beim
Veröffentlichen aus dem Formular kann ein genau gleichzeitig laufendes
Autosave die eben veröffentlichte Arbeitskopie erneut anlegen; sie erscheint
dann als veraltete Arbeitskopie und lässt sich verwerfen. Gleichzeitiges
Bearbeiten derselben Arbeitskopie führt bis R63 zur Regel „der letzte
Autosave gewinnt". Migration `1.0.20-working-copy` ergänzt
`page.published` und die Tabelle `page_draft`.

## Gemeinsames Bearbeiten in Echtzeit

Seit R63 bearbeiten mehrere Benutzer dieselbe Seite gleichzeitig und sehen
Cursor, Markierung und Namen der anderen. Alle arbeiten auf derselben
Arbeitskopie: Was einer tippt, erscheint bei den anderen, ohne dass jemand
speichern muss; „Publish changes" veröffentlicht den gemeinsamen Stand.
Die Statusleiste unter der Überschrift zeigt mit grünem Punkt, dass die
Live-Sitzung steht, und daneben, wer gerade mitbearbeitet: ein Chip je
Benutzer mit Initiale in der Farbe seines Cursors. Rechts steht der Stand
des automatischen Speicherns.

- **Ablauf:** Beim Öffnen des Editors verbindet sich der Browser per
  WebSocket mit `/ui/page/{id}/collab` und erhält die bisherigen
  Änderungen der Arbeitskopie; der erste Browser auf einer leeren
  Arbeitskopie übernimmt den Inhalt des Formulars. Der Editor erscheint
  erst nach dem Abgleich, damit niemand auf einer leeren Seite tippt.
  Die Zusammenführung läuft im Browser (Yjs); der Server reicht die
  Änderungen durch und speichert sie, ohne sie zu interpretieren. Auch
  Name und Labels der Seite sind Teil des gemeinsamen Dokuments: Was einer
  dort ändert, erscheint bei den anderen im Feld (kurz grün umrandet), und
  jedes Veröffentlichen nimmt die gemeinsamen Werte.
  Rückgängig und Wiederholen betreffen nur die eigenen Eingaben.
- **Zugang:** Der Socket verlangt dieselbe Sitzung wie der Editor, das
  Bearbeitungsrecht an der Seite und die eigene Herkunft der Anwendung;
  Gäste mit Schreibrecht dürfen wie im Editor. Verliert jemand das Recht,
  wird die Verbindung innerhalb einer halben Minute getrennt.
- **Veröffentlichen** aus einem Live-Editor oder von der Seitenansicht
  beendet die Sitzung nicht: Die anderen Editoren erfahren die neue
  Revision und wer veröffentlicht hat („maria published the page at …"),
  bearbeiten weiter und veröffentlichen später selbst, ohne Konflikt. Die
  Statusmeldung dazu steht zehn Sekunden in der Statusleiste.
- **Verwerfen** der Arbeitskopie sowie Änderungen von außerhalb des
  gemeinsamen Dokuments (Client-API, MCP, ein Editor ohne Live-Sitzung)
  beenden die Live-Sitzung aller Beteiligten. Deren Editor wird
  schreibgeschützt, der Text bleibt zum Kopieren stehen, und eine
  Hinweisbox bietet „Reload editor" an. Veröffentlichen aus einem Formular
  mit veralteter Revision wird weiterhin mit 409 abgelehnt; die Meldung
  dazu erscheint als schließbare Hinweisbox über dem Formular.
- **Ohne WebSocket** (etwa ein Proxy ohne Upgrade) fällt der Editor nach
  wenigen Sekunden auf das Verhalten von R62 zurück: automatisches Speichern
  der Arbeitskopie, aber keine Live-Anzeige; die Statuszeile sagt es.

Grenzen: Die mobile App nimmt seit ihrer Version 1.2 mit demselben
Mechanismus teil (ihr Editor öffnet den Collaboration-Socket mit dem
Sitzungscookie). Die Live-Sitzungen
einer Seite liegen im Speicher einer Anwendungsinstanz; bei mehreren
Instanzen hinter einem Lastverteiler müssen die Bearbeiter derselben Seite
auf derselben Instanz landen (Sitzungsbindung), sonst sehen sie einander
nicht. Ein Browser, der die Verbindung verliert, verbindet sich bis zu fünf
Mal neu. Die Änderungen werden in `page_collab_update` gespeichert und
regelmäßig durch einen Browser verdichtet; Migration
`1.0.21-live-collaboration`. Proxy-Einstellungen in
[production.md](production.md#live-bearbeiten-hinter-dem-proxy).
