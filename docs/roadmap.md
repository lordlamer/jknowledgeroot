# Roadmap zur Produktionsreife

Stand: 8. November 2026. Grundlage ist die Code- und Build-Prüfung vom 12. September 2026.

Ziel ist eine sicher betreibbare, reproduzierbar gebaute Version mit getesteten
Zugriffsrechten, Migrationen und Wiederherstellung. Der aktuelle Stand ist noch
nicht zur Produktion freigegeben.

## Arbeitsweise und Status

- Die Punkte werden in der folgenden Reihenfolge in überschaubaren Änderungen bearbeitet.
- Jeder Punkt bekommt passende Prüfungen; erledigt ist er erst, wenn seine Abnahmekriterien erfüllt sind.
- Nach jeder Umsetzung werden hier Status, Prüfergebnis und verbleibende Einschränkungen dokumentiert.
- Dependency-Updates erfolgen getrennt von fachlichen Änderungen, soweit sinnvoll. Zielversionen und Supportstatus werden bei der Umsetzung erneut geprüft.
- Änderungen an bereits angewendeten Datenbankschemata erfolgen über neue Migrationen.
- Offene Produktentscheidungen werden vor der davon abhängigen Implementierung geklärt. Unabhängige Arbeiten können weitergehen.

**Der vereinbarte Funktionsumfang für 1.0 ist umgesetzt und lokal geprüft.**
R35 erweitert das Verschieben auf berechtigte Bearbeiter; R36 ergänzt
Passwortwiederherstellung per bestätigter Mailadresse. Als Nächstes steht die
praktische Abnahme mit eigenen Inhalten und Rollen an. Weitere Funktionswünsche
werden anhand dieser Nutzung priorisiert; offene Betriebs- und Release-Abnahmen
bleiben Voraussetzung für die Produktionsfreigabe.

R01 bis R34 sind umgesetzt und geprüft; die vollständige gehostete CI
einschließlich Release-Schutztests und Graph-Übermittlung besteht für `6722957`.
R35/R36 und weitere Oberflächenänderungen sind seit PR #263 (`dae3244`) auf
`master`; die gehostete CI dafür scheiterte im Browser-Test. R37 behebt dies,
und der gehostete Lauf für den gemergten Stand `2f3f345` besteht vollständig.
R38 hebt die Basisimages auf die Digests vom 17. Oktober 2026 an; der
gehostete Lauf für `00cebae` besteht ebenfalls vollständig. R39 veröffentlicht
den Kandidaten als Tag `v1.0.0-rc.2` (Commit `4620661`) auf Docker Hub.
R33 ergänzt die per API geprüften GitHub-Einstellungen für einen alleinigen
Entwickler; R34 weist den regulären PR-Merge unter diesen Regeln nach.
Der in R30 abgeglichene GitHub-Graph enthält alle 199 erwarteten
Maven-Pakete; der aktuelle OSV-Scan ist ohne Treffer. R42 veröffentlicht den
Kandidaten `1.0.0-rc.3` (Commit `46c5aa0`) auf Docker Hub und erstmals als
GitHub-Release mit der geprüften JAR. R43 entfernt auf Entscheidung des
Eigentümers die manuelle Release-Bestätigung; ein gepushter Tag veröffentlicht
nach erfolgreichem `verify` ohne weiteren Schritt. Verbleibende
OS-Paketbefunde, TLS/Proxy, produktive Last, Alarmierung sowie
eigene Backup-/Wiederanlaufzeiten sind vor der Produktionsfreigabe gemäß
[release.md](release.md) abzunehmen. Vor einem Release sind die Prüfungen für
dessen konkreten Commit erneut auszuführen. Das
[Abnahmeprotokoll](operational-acceptance.md) hält die offenen Angaben und
Nachweise fest; [container-findings.md](container-findings.md) und
[database-findings.md](database-findings.md) enthalten die getrennte technische
Einordnung der Restbefunde.

Die anfängliche GitHub-Prüfung vom 19. September zeigte fehlenden Branch-/Tag-Schutz
und eine fehlende Umgebung `release`. R32 aktiviert inzwischen zwei Basis-Rulesets
gegen das Umschreiben/Löschen der Hauptbranch-Historie und bestehender Release-Tags.
Der Eigentümer arbeitet allein. R33 aktiviert PR-Pflicht und den erforderlichen
Check `verify` ohne fremde Review-Freigabe. Die in R33 eingerichtete
Umgebung `release` mit eigener Bestätigung ist seit R43 wieder entfernt; die
Registry-Secrets bleiben auf Repository-Ebene.

Am 13. September wurde der vorhandene [erfolgreiche GitHub-Lauf](https://github.com/lordlamer/jknowledgeroot/actions/runs/34764388748)
für `508ac87` geprüft: Verify einschließlich Build, Scans und Wiederherstellung
erfolgreich, Veröffentlichung übersprungen. Dieser ältere Nachweis deckt R19–R28 nicht ab.
Am 16. September wurde der aktuelle Stand bis `85efac8` auf `origin/master`
übertragen. Der [erste aktuelle GitHub-Lauf](https://github.com/lordlamer/jknowledgeroot/actions/runs/35145172029)
scheiterte an der mobilen Browserprüfung. Die Korrektur ist als `9329b03`
committet und gepusht; der [anschließende GitHub-Lauf](https://github.com/lordlamer/jknowledgeroot/actions/runs/35148713003)
ist vollständig erfolgreich. Die Ergebnisse und Grenzen stehen in R29.

R23 bis R25 ergänzen den gewünschten Funktionsumfang und sind als `155e710`
committet. Die damalige Administratorregel für Verschiebungen wird durch R35
ersetzt; der inzwischen bestätigte E-Mail-Passwortreset wird mit R36 umgesetzt.
R27 ist als `03735d5` committet. R28 verbessert die daraus gemessene breite
Seitenhierarchie, ist lokal geprüft und als `85efac8` committet.

Die Einträge R01–R26 dokumentieren jeweils den damaligen Prüfstand. Hinweise auf
damals noch fehlende spätere Schritte oder ausstehende Commits sind historische
Nachweise; maßgeblich für die aktuellen offenen Arbeiten ist diese Übersicht.

### Noch offen bis zur Produktionsfreigabe

- [x] Zusätzlichen Funktionsumfang R23–R25 lokal abnehmen: Passwortänderung im Profil, Seitenverschieben und Versionsvergleich.
- [x] Erweiterungen R35/R36 lokal abnehmen: Verschieben durch berechtigte
  Bearbeiter und Passwort vergessen per bestätigter E-Mail.
- [ ] Zielsystem, Domain, Betreiber/Vertretung, erwartete Nutzer-/Datenmengen und Betriebsgrenzen festlegen.
- [x] Branch-/Tag-Schutz, PR-Pflicht mit erfolgreichem `verify` und eigene
  Release-Bestätigung konfigurieren (R32/R33); die Bestätigung ist in R43 auf
  Entscheidung des Eigentümers wieder entfallen.
- [x] Jackson 2.21.5/3.1.5 und DOMPurify 3.4.15 auf die korrigierten Versionen
  gehoben, OSV-Scan lokal ohne Treffer (R37); gehosteter Nachweis steht aus.
- [x] Grüner gehosteter CI-Lauf für den korrigierten Stand (R37, `2f3f345`).
- [ ] Klären, warum PR #263 trotz fehlgeschlagenem Pflicht-Check `verify`
  zusammengeführt werden konnte; Regel gegebenenfalls nachschärfen. PR #264
  wurde regelkonform erst nach grünem Check gemergt.
- [x] Tatsächlichen Freigabe-/Publish-Ablauf mit Tag `v1.0.0-rc.2` durchgespielt (R39).
- [x] Tag `v1.0.0-rc.3` gesetzt, Umgebung `release` bestätigt und das erste
  GitHub-Release mit JAR, `SHA256SUMS` und Auditberichten geprüft (R42).
- [x] Manuelle Release-Freigabe abgeschafft: Umgebung `release` und
  Schutzskript entfernt, Tag-Push veröffentlicht direkt (R43).
- [ ] Release-Manifest, Images und Scanberichte des Tag-Laufs vor Ablauf der
  CI-Aufbewahrung archivieren; eigenes, auf das Repository begrenztes
  Docker-Hub-Token für die automatische `latest`-Veröffentlichung einrichten.
- [ ] Staging mit tatsächlichem Proxy, gültigem TLS-Zertifikat und passender Netzfreigabe abnehmen; eigene Altinhalte, Rollen, Gastzugriff, Redaktion und Anhänge prüfen.
- [ ] Repräsentative Last messen, Antwortzeit-/Fehlergrenzen festlegen und externe Alarmierung praktisch testen.
- [ ] Gemeinsame DB-/Dateisicherung außerhalb des App-Hosts einrichten; Restore/Upgrade/Rollback mit eigenen Daten prüfen und zulässigen Datenverlust sowie Wiederanlaufzeit nachweisen.
- [ ] Aktuelle Sicherheitsberichte einschließlich Betreiberproxy bewerten, insbesondere die in R38 je Befund vorbereiteten mittleren OS-Befunde ohne Fix, verbleibende Befunde mit Verantwortlichen und Prüftermin entscheiden; anschließend Freigabe dokumentieren, Images veröffentlichen und Nachweise dauerhaft archivieren.

## 1. Build und Sicherheit

### R01 – Verlässlichen Build herstellen

- [x] Erledigt am 12. September 2026
- **Befund:** `PageControllerTest` verwendet einen veralteten Konstruktor. `mvn -B test` scheitert bei der Testkompilierung. CI verwendet Java 21, das Projekt Java 25; der Wrapper verwendet Maven 3.5.2.
- **Umsetzung:** Testaufbau an Sterne, Kommentare und Labels anpassen; vorhandene Testfehler beheben; Java-Versionen in POM, CI und Container abstimmen; Maven-Wrapper aktualisieren und für CI verwenden.
- **Abnahme:** Wrapper-Build mit `verify` läuft auf der gewählten Java-Version erfolgreich. Kein aktiver Test wird zur Umgehung eines Fehlers deaktiviert. Die zwei bereits deaktivierten Integrationstestklassen bleiben als offene Arbeit in R13 sichtbar.
- **Umgesetzt:** Testkonstruktor um die drei fehlenden DAO-Mocks ergänzt. GitHub Actions und vorhandene Travis-Konfiguration auf Java 25 und Wrapper-`verify` umgestellt; POM und Container verwenden bereits Java 25. Maven Wrapper 3.3.4 als `only-script` für Maven 3.9.16 neu erzeugt; altes Wrapper-JAR entfernt. Download mit SHA-256 abgesichert, Zeilenenden der Wrapper-Skripte in `.gitattributes` festgelegt und Build-/Startbefehle im README dokumentiert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress clean verify` unter Windows mit Temurin JDK 25 und Maven 3.9.16: **BUILD SUCCESS**. 27 Tests erfasst, davon **17 erfolgreich, 10 bereits zuvor deaktiviert**, keine Fehler. Ausführbares JAR erzeugt. Shell-Wrapper mit `bash -c 'sh ./mvnw --version'` unter Git Bash geprüft; Maven 3.9.16 und Java 25 bestätigt. Maven-Archiv vor Übernahme des SHA-256-Wertes gegen die veröffentlichte SHA-512-Prüfsumme geprüft. `git diff --check` ohne Fehler.
- **Verbleibende Einschränkungen:** Gehostete CI und Linux-Container wurden nicht ausgeführt. Die 10 übersprungenen Tests gehören zu den zwei bekannten Integrationstestklassen in R13. Bestehende Deprecation-/JVM-Warnungen bleiben für die Dependency-Arbeiten sichtbar; ein echter Datenbank-/Storage-Start ist mit R01 nicht abgedeckt.

### R02 – Seitenrechte in der REST-API durchsetzen

- [x] Erledigt am 12. September 2026
- **Befund:** `GET /page` und `GET /page/{id}` prüfen keine individuellen Seitenrechte. Die Rollenprüfung erlaubt normalen Benutzern den Zugriff auf diese Endpunkte.
- **Umsetzung:** Berechtigungen für Listen und Einzelabrufe konsistent mit der Oberfläche prüfen; weitere Zugriffswege einschließlich Dateien, Suche und Hierarchie auf dieselbe Regel prüfen.
- **Abnahme:** Benutzer ohne Leserecht erhalten weder Inhalt noch vertrauliche Metadaten geschützter Seiten. Tests decken Gast, normalen Benutzer, Gruppenmitglied und Administrator sowie fremde Seiten-IDs ab.
- **Umgesetzt:** REST-Listen filtern Seiten über den gemeinsamen `PagePermissionDao`. Einzelabrufe und die ID-Abfrage der Liste verweigern unberechtigten Zugriff mit 403 vor dem Laden der Inhalte; fehlende Datensätze werden bei erlaubtem Zugriff mit 404 beantwortet. Lesbare Unterseiten geben die ID geschützter Eltern in der API als `null` zurück; die Brotkrümelnavigation enthält nur lesbare Vorfahren. Auch das Löschen eines Kommentars verlangt jetzt Leserecht auf die Seite, bevor Kommentare geladen oder geändert werden. Damit kann eine beliebige, nicht vorhandene Kommentar-ID keine fremde Kommentarliste mehr offenlegen.
- **Weitere Zugriffswege geprüft:** Dateien prüfen bereits das Leserecht auf ihre tatsächliche Seite, einschließlich Metadaten und beider REST-Downloadadressen. Suche und Seitenleiste filtern nach Leserechten; gemerkte Seiten werden in `PageStarImpl.listStarredPages` nach aktuellen Rechten gefiltert. Vorhandene Filter beibehalten und Datei-/Seitenleisten-Regressionsfälle ergänzt.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 55 Tests erfasst, davon **45 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 28 neue Testfälle decken REST-Filter und direkte Seiten-IDs, Weitergabe der Benutzer-ID an die Berechtigungsprüfung, Gastzugriff, erlaubte Benutzer-/Gruppen-/Admin-Szenarien, Elternmetadaten, Kommentarzugriff, Seitenleiste und Dateien ab. `git diff --check` ohne Fehler.
- **Testgrenzen:** Die REST-Tests verwenden echte Controller und die Spring-Security-Filterkette mit simuliertem Benutzerkontext und gemockten DAOs. Sie prüfen die Durchsetzung der Berechtigungsentscheidung; Gruppenmitgliedschafts-SQL, echter Login und Sitzungspersistenz werden damit nicht integriert getestet und bleiben in R03/R13. Die REST-Liste filtert vor der Ausgabe, aber noch nach der Datenbank-Pagination; dadurch können Ergebnisseiten kürzer ausfallen. Die Optimierung einschließlich Pagination bleibt in R10.

### R03 – Echten Login und Sitzungen korrigieren

- [x] Erledigt am 12. September 2026
- **Befund:** Das vom AuthenticationProvider erzeugte `KnowledgerootUserToken` meldet `isAuthenticated=false`; ein isolierter Laufzeittest bestätigt dies. Tests mit `@WithMockUser` prüfen diesen Login-Pfad nicht.
- **Umsetzung:** Authentifizierungsstatus korrekt setzen; Login, geschützte Folgerequests und Logout mit echten Anwendungstokens testen; Verhalten bestehender Sitzungen bei Kontosperrung und Rollenentzug festlegen und durchsetzen.
- **Abnahme:** Erfolgreicher Login erlaubt berechtigte Folgerequests, fehlgeschlagener Login keine. Logout beendet die Sitzung. Kontosperrung und Rechteentzug wirken gemäß dokumentierter Regel.
- **Umgesetzt:** Der Provider erzeugt nach erfolgreicher Passwort- und Kontoprüfung ein authentifiziertes Anwendungstoken; dessen Rollen stammen aus dem geladenen Benutzerkonto. Ungültige Zugangsdaten und fehlerhafte Legacy-Hashformate führen zur kontrollierten Login-Ablehnung. Login und Kontosuche normalisieren den Namen mit `Locale.ROOT`. Ein nicht authentifiziertes Token liefert keinen angemeldeten Benutzerkontext mehr.
- **Sitzungsregel:** Vor der Autorisierung eines Folgerequests wird das aktive, nicht gelöschte Konto anhand seiner unveränderlichen Benutzer-ID neu geladen. Sperrung, Löschung und jede Änderung zwischen USER und ADMIN beenden die jeweilige Sitzung bei ihrem nächsten Request; anschließend ist eine neue Anmeldung nötig. Eine Umbenennung aktualisiert den Sitzungskontext unter Beibehaltung der Benutzer-ID. Datenbankfehler brechen den Request vor dem Anwendungsendpunkt ab. Bereits laufende Requests werden nicht nachträglich abgebrochen. Logout beendet die aktuelle Sitzung.
- **Persistenz:** Login und Sitzungsprüfung verwenden ausdrücklich dasselbe SecurityContextRepository. Aktualisierte Kontexte werden gespeichert, ohne das Kontextobjekt paralleler Requests zu verändern. Die bisher berechnete Serialisierungskennung des Anwendungstokens ist explizit festgeschrieben; alte, nicht authentifizierte Tokens werden bei erneuter Verwendung abgemeldet. Die Betriebsregeln sind auch im README dokumentiert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 75 Tests erfasst, davon **65 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 20 neue Fälle prüfen echten Formularlogin, geschützte Folgerequests, Fehlversuche, defekte Hashformate, CSRF bei Login und Logout, Wechsel der Session-ID beim Login, Logout, mehrere Sitzungen eines gesperrten Kontos, beide Richtungen einer Rollenänderung, Umbenennung mit Wiedervergabe des alten Logins, Serialisierung und Wiederherstellung des SecurityContext, alte Tokens, Datenbankausfall und serverunabhängige Namensnormalisierung. `git diff --check` ohne Fehler.
- **Testgrenzen:** Die neuen Tests verwenden den echten Provider, Benutzerkontext und die Security-Filterkette mit `MockHttpSession`; Datenbankzugriffe sind gemockt. SQL gegen MariaDB, JDBC-Sitzungspersistenz und ein Deployment mit mehreren Instanzen bleiben in R13. Pro authentifiziertem Request fällt eine Kontodatenbankabfrage an. Modernisierung der Passwortspeicherung und Login-Drosselung bleiben in R06; die alten Spring-Session-Abhängigkeiten werden in R07 bereinigt.

### R04 – Sichere Ersteinrichtung und Migrationen

- [x] Erledigt am 12. September 2026
- **Befund:** Liquibase aktiviert fest `development, production`; frische Installationen erhalten dadurch Demodaten einschließlich eines Admin-Kontos mit festem Passwort-Hash.
- **Umsetzung:** Demodaten ausdrücklich auf Entwicklung begrenzen; sichere Einrichtung des ersten Administrators vorsehen; Umgang mit vorhandenen Demo-Konten dokumentieren. Session-Schema über einen definierten Migrationsprozess verwalten.
- **Abnahme:** Eine frische Produktionsdatenbank enthält keine Demo-Konten oder Demo-Inhalte. Erstzugang benötigt individuell gesetzte Zugangsdaten. Wiederholter Start und Upgrade einer bestehenden Datenbank funktionieren ohne Datenverlust.
- **Umgesetzt:** Liquibase verwendet standardmäßig ausschließlich den Schema-Kontext `production`. Demodaten erfordern ausdrücklich das Entwicklungsprofil und die Demo-Einstellung; eine gleichzeitige Aktivierung des Produktionsprofils wird abgelehnt. Der historische Demo-Changeset verlangt jetzt `@development` und verweigert den erstmaligen Import in eine Datenbank mit vorhandenen Benutzern. Die historischen SQL-Dateien bleiben unverändert.
- **Erstzugang:** Nach den Migrationen legt der Bootstrap in einer noch unbenutzten Datenbank genau einen aktiven Administrator aus `KR_BOOTSTRAP_LOGIN` und `KR_BOOTSTRAP_PASSWORD` an. Fehlende oder ungültige Werte verhindern den Start. Kontoerstellung, Auditfelder und Setup-Markierung sind transaktional; eine gesperrte Setup-Zeile serialisiert parallele Instanzen. Vorhandene Konten werden nie überschrieben. Nach abgeschlossener Einrichtung werden keine Bootstrap-Zugangsdaten mehr benötigt; auch das spätere Entfernen aller Konten öffnet die Einrichtung nicht erneut.
- **Upgrade und Sitzungen:** Aktive Konten mit dem bekannten Demo-Passworthash verhindern einen Start außerhalb des Demo-Modus; die Bereinigung und Wiederherstellung sind in [installation.md](installation.md) dokumentiert. Eine bestehende Installation ohne aktiven Administrator wird ebenfalls abgelehnt. Neue Changesets `1.0.5` und `1.0.6` verwalten Session-Schema und Setup-Markierung. Kompatible, zuvor von Spring Boot angelegte Session-Tabellen werden samt Daten übernommen; Springs eigene Schemainitialisierung ist deaktiviert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 90 Tests erfasst, davon **80 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 15 neue Tests verwenden eine isolierte MariaDB 12.2.2 über Testcontainers. Geprüft sind Neuinstallation, fehlende/ungültige Zugangsdaten, Spring-Initialisierungsreihenfolge, wiederholter Start, konkurrierender Bootstrap, Rollback nach einem INSERT, deaktivierte/entfernte Administratoren, Demo-Profilregeln und Upgrade anhand der historischen Changesets. Konten, Inhalte und Changeset-Checksummen bleiben beim Upgrade erhalten; JDBC-Sitzungen lassen sich speichern, wiederlesen, übernehmen und kaskadierend löschen. `git diff --check` ohne Fehler.
- **Testgrenzen und Betrieb:** Der Wrapper-Build benötigt jetzt Docker; Testcontainers-Abhängigkeiten verwenden die vom bestehenden Boot-BOM verwaltete Version. Die privaten lokalen Konfigurationen und bestehende Dienste wurden nicht verändert. Die Tests starten die Migrations-/Bootstrap-Konfiguration und das JDBC-Session-Repository, aber noch keine vollständige Anwendung mit HTTP und Storage. Diese breitere Integration bleibt in R13. Das Legacy-Hashverfahren bleibt bis R06 bestehen; Produktionskonfiguration, getrennte Datenbankrollen und Release-/Restore-Erprobung folgen in R12/R14. Inkompatibel manuell veränderte Session-Schemata werden nicht automatisch repariert.

### R05 – Öffentliche Rechte bewusst festlegen

- [x] Erledigt am 12. September 2026
- **Befund:** Gäste können Seiten auf oberster Ebene erstellen. Neue Seiten erhalten automatisch Gast-Leserechte, auch unter einer geschützten Elternseite. Bearbeitungsrechte erlauben derzeit ebenfalls die Verwaltung der Seitenberechtigungen.
- **Beschlossene Regel:** Neue Unterseiten erben dynamisch von ihrer Elternseite. Erstellung erfordert deren Bearbeitungsrecht, auch für Gäste. Hauptseiten angemeldeter Benutzer sind zunächst nur für Ersteller und Admins zugänglich. Wenn Gast-Erstellung für Hauptseiten erlaubt ist, entstehen öffentlich lesbare Seiten ohne automatische Gast-Bearbeitungsrechte. Abweichende Freigaben erfordern eine ausdrückliche Entscheidung; die Verwaltung ist vom Bearbeiten getrennt und Administratoren vorbehalten.
- **Abnahme:** Die beschlossene Berechtigungsmatrix ist dokumentiert und für Oberfläche und API getestet. Geschützte Inhalte werden nicht unbeabsichtigt veröffentlicht; bestehende Daten werden bei Regeländerungen berücksichtigt.
- **Umgesetzt:** Changeset `1.0.7` ergänzt den Vererbungsmodus; vorhandene Seiten behalten ihre bisherigen eigenen Rechte. Die gemeinsame Berechtigungsprüfung löst die Elternkette dynamisch auf und verweigert normalen Benutzern/Gästen Zugriff bei ungültiger oder zyklischer Vererbung. Admins können im Editor ausdrücklich zu eigenen Rechten wechseln (Kopie der aktuell wirksamen Freigaben) oder lokale Rechte zugunsten der Vererbung entfernen. Lokale Freigabeänderungen sind während der Vererbung gesperrt. Berechtigungsliste, Benutzer-/Gruppenauswahl, direkte Endpunkte und Berechtigungsfelder im Speicherformular verlangen Adminrechte; unerlaubte Felder werden vor Inhaltsänderungen abgelehnt.
- **Erstellung:** UI und REST verwenden denselben transaktionalen Erstellungsservice für Inhalt, Standardrechte und Labels. Auditdaten kommen aus der Sitzung; REST liefert die erzeugte Seiten-ID zurück. Neue Unterseiten erhalten keine zusätzlichen Ersteller-/Gastfreigaben, die spätere Elternänderungen umgehen könnten. `KR_ALLOW_GUEST_ROOT_CREATION` steuert Gast-Hauptseiten und ist standardmäßig `false`. Gast-Unterseiten richten sich unabhängig davon nach den Elternrechten. Regeln, Migration und Bedienung sind in [access-control.md](access-control.md) und README dokumentiert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 121 Tests erfasst, davon **111 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 31 neue Fälle prüfen bestehende Benutzer-/Gruppen-/Gast-/Admin-Rechte, fremde Berechtigungs-IDs, mehrstufige Vererbung und Entzug, explizite Ausnahmen und Rückkehr zur Vererbung, ungültige Hierarchien, Gast-Erstellung, private Hauptseiten, Auditdaten und Rollback sowie HTTP-/Formularzugriff und gerenderte Thymeleaf-Ansichten. Der MariaDB-Upgrade-Test bestätigt den Erhalt bestehender Seiten und Freigaben. `git diff --check` ohne Fehler.
- **Testgrenzen:** MariaDB-Tests verwenden echte SQL-Abfragen; HTTP-/Template-Tests verwenden die echte Filterkette, Controller und den Erstellungsservice mit gemockten DAOs. Ein interaktiver Browsertest der HTMX-Moduswechsel und vollständige HTTP-/Datenbank-/Storage-Integration bleiben in R13. Die Vererbung benötigt zusätzliche Abfragen entlang der Elternkette; Optimierung folgt in R10. Vorhandene lokale Ausnahmen bleiben bewusst unabhängig von Elternänderungen. Bestehende Gast-Bearbeitungsrechte bleiben erhalten und erlauben Gast-Unterseiten, aber keine Freigabeverwaltung.

### R06 – Passwortspeicherung und Login-Schutz modernisieren

- [x] Erledigt am 12. September 2026
- **Befund:** Eigene SHA-256-Passworthashes mit 1.000 Wiederholungen werden auch für neue Passwörter verwendet.
- **Umsetzung:** Etablierten PasswordEncoder mit geeignetem Verfahren und Kostenparametern einsetzen; vorhandene Hashes beim erfolgreichen Login migrieren; Passwortbehandlung in UI und API vereinheitlichen; Login-Drosselung und sichere Fehlerbehandlung ergänzen.
- **Abnahme:** Neue Passwörter verwenden das neue Verfahren. Bestandsnutzer können sich anmelden und ihre Hashes werden migriert. Ungültige Hashes verursachen keine unkontrollierten Serverfehler. Passwortwechsel und Drosselung sind getestet.
- **Umgesetzt:** Ein gemeinsamer `PasswordService` verwendet Springs PBKDF2-HMAC-SHA-256 mit 600.000 Iterationen, zufälligem 16-Byte-Salt und versioniertem Speicherformat. Admin-UI, REST-API und Erst-Admin setzen damit neue Passwörter. Neue Werte haben 16–128 Zeichen; Leerzeichen bleiben unverändert. Leere/fehlende Werte und der bisherige Maskierungswert `***` erhalten bei Updates das Passwort. Ungültige neue Werte ergeben 400; REST-Antworten enthalten weder Klartextpasswort noch Verifier.
- **Migration:** Erfolgreiche Legacy-Logins werden ohne rückwirkende Mindestlänge migriert. Das Schreiben vergleicht Benutzer-ID und bisherigen Hash und überschreibt dadurch keine gleichzeitige Passwortänderung. Benutzerkontext und abschließende Kontoprüfung verwenden die ursprüngliche Benutzer-ID. Defekte Hashformate und übergroße Legacy-Parameter werden begrenzt und kontrolliert abgelehnt. Die bekannten Demo-Verifier werden ausdrücklich nicht automatisch migriert, damit die Produktionssperre aus R04 bis zum tatsächlichen Passwortwechsel erhalten bleibt.
- **Drosselung und Sitzungen:** Changeset `1.0.8` speichert Zähler für normalisierte Loginnamen und Quelladressen in MariaDB. Standard sind fünf Versuche pro Konto und 30 pro Quelle in 60 Sekunden; alle Versuche werden vor dem Hashvergleich atomar reserviert. Mehrere Instanzen und Neustarts teilen dieselben Quoten. Die Anwendung übernimmt die Servlet-Gegenstellenadresse, ohne selbst Forwarded-Header auszuwerten. Passwortänderungen beenden bestehende Sitzungen beim nächsten Request über einen Verifier-Änderungsmarker. Vor R06 gespeicherte Sitzungen benötigen einmalig eine neue Anmeldung. Regeln, Konfiguration, Demo-Ausnahme und Rollbackgrenzen stehen in [authentication.md](authentication.md).
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 154 Tests erfasst, davon **144 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 33 zusätzliche Fälle prüfen moderne/Legacy-Hashes, Salt, Unicode/Leerzeichen und Eingabegrenzen, defekte Verifier, UI-/API-Konsistenz und fehlende Passwortausgabe, echte MariaDB-Migration samt konkurrierendem Passwortwechsel, Quoten über parallele Instanzen, Fensterablauf und Adressbegrenzung, Datenbankausfall, ignorierte fremde Forwarded-Header und Sitzungsinvalidierung. Der Installationstest bestätigt moderne Erst-Admin-Passwörter. `git diff --check` ohne Fehler.
- **Testgrenzen:** Hashkosten und Quoten müssen vor dem Release unter der tatsächlichen Produktionslast vermessen werden. Konten mit verbrauchten Quoten sind auch mit korrektem Passwort bis zum nächsten Fenster blockiert; Quellen hinter einem Proxy teilen ohne gezielte Konfiguration dessen Quote. Proxy-Vertrauen und Deployment bleiben in R12/R13. Vollständige HTTP-/JDBC-Sitzungsintegration und Betriebsüberwachung sind weiterhin offen. Eine Version vor R06 kann migrierte Passwörter nicht prüfen; der Rollbackweg muss dies berücksichtigen.

## 2. Abhängigkeiten und unterstützte Plattform

### R07 – POM bereinigen und Spring aktualisieren

- [x] Erledigt am 12. September 2026
- **Befund:** Spring Boot 3.5.14; zusätzlich Spring Session 1.3.5.RELEASE neben Core/JDBC 3.5.6. Ungenutztes JavaFaker zieht SnakeYAML mit Android-Classifier 1.23 neben SnakeYAML 2.4 in den Klassenpfad.
- **Umsetzung:** Alte Session-Abhängigkeit und ungenutztes JavaFaker entfernen; redundante Logging- und WebJars-Locator-Abhängigkeiten bereinigen; Spring-Boot-4.x-Migration auf eine unterstützte Linie durchführen. Explizite Liquibase-Version gegen das Boot-Management prüfen. Transitive Abhängigkeiten wie die derzeit verwendete `javax.xml.bind`-API beim Bereinigen berücksichtigen.
- **Abnahme:** Keine konkurrierenden alten Session-/SnakeYAML-Generationen im Klassenpfad. Unterstützte Boot-Version, erfolgreiche Tests und echter Anwendungsstart. Dependency-Baum und Schwachstellenscan sind geprüft; relevante Funde sind behoben oder mit konkreter Begründung bewertet.
- **Umgesetzt:** Spring Boot 4.1.1 mit den modularen Web-MVC-, Liquibase-, JDBC-Session- und Test-Startern; Spring Security 7.1.1, Session 4.1.1, Jackson 3.1.5 und Liquibase 5.0.3 über Boot verwaltet. HTMXs Spring-/Thymeleaf-Integration auf 5.1.0, Testcontainers-Artefakte auf die verwaltete 2.x-Generation umgestellt. Alte Session-Bibliothek, JavaFaker, redundante Logging-/Locator-Abhängigkeiten, ungenutzter Mail-Starter und PostgreSQL-Treiber entfernt. WebJars verwenden `locator-lite`. Lombok folgt dem BOM; Milestone-Repositories und das entfernte Plugin-Flag `executable` entfallen. JAR-Start weiterhin mit `java -jar`.
- **Kompatibilität:** Tests auf die neuen Paketnamen, `@MockitoBean` und Jackson 3 umgestellt. `javax.xml.bind.DatatypeConverter` in Legacy-Passwort-/Dateihashes durch JDK `HexFormat` ersetzt, ohne die gespeicherte Darstellung zu ändern. JDBC-Schema bleibt unter Liquibase; die veraltete Property `spring.session.store-type` entfällt. MinIO benötigt weiterhin Jackson 2 in einem separaten Namensraum; MVC verwendet Jackson 3.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress clean verify`: **BUILD SUCCESS**, insgesamt **155 Tests erfasst, 145 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. Der neue Failsafe-Test startet das fertig gebaute JAR zweimal mit echtem HTTP-Server und isolierten MariaDB-/MinIO-Containern. Login mit CSRF, Admin-API über JPA, gerenderte Admin-Seite, Passwortausblendung, versionslose WebJars, JDBC-Sitzung nach Neustart ohne Bootstrap-Zugangsdaten und Logout bestehen. Dependency-Baum und JAR-Inhalt bestätigen nur aktuelle Session-Module und SnakeYAML 2.6. `git diff --check` ohne Fehler.
- **Sicherheitsprüfung:** Wiederholbares OSV-Skript für aufgelöste Maven- und npm-WebJar-Versionen ergänzt. Tomcat ausdrücklich auf 11.0.25 angehoben, da der Boot-BOM-Stand 11.0.24 neue Sicherheitsfunde hatte. Nach dem Update: 303 Paketversionen geprüft, zehn Zuordnungen zu neun Advisories bleiben für Sanitizer, MinIO/Bouncy Castle und CKEditor/lodash-es. Jeder Fund ist in [dependencies.md](dependencies.md) mit Voraussetzungen, Grenzen und konkretem R08-Folgeschritt bewertet; der Scanner meldet weiterhin Exitcode 1 und unterdrückt keine Funde. Dies ist keine Produktionsfreigabe.
- **Testgrenzen:** Der MinIO-Container ist eine festgelegte Kompatibilitätsfixture. Vollständige Browser-/Upload-/Downloadtests, Image-/CI-Plugin-Scans und gemischter Betrieb alter/neuer Versionen sind nicht nachgewiesen. Weitere Betriebshärtung und Releaseprüfung bleiben R08 sowie R11–R14. Der neue Starttest ersetzt die beiden deaktivierten Integrationstestklassen noch nicht.

### R08 – Sanitizer, Editor und weitere Bibliotheken aktualisieren

- [x] Erledigt am 12. September 2026
- **Umsetzung:** HTML Sanitizer von 20240325.1 mindestens auf 20260102.1 oder eine geeignete neuere Version aktualisieren; CKEditor vom nicht mehr unterstützten Classic-Predefined-Build auf eine unterstützte Installation migrieren; MinIO-SDK, Commons IO und verwendete Frontend-Bibliotheken gezielt prüfen und aktualisieren.
- **Einordnung:** Für die alte Sanitizer-Version existiert CVE-2025-66021. Die speziellen Voraussetzungen der veröffentlichten Schwachstelle wurden in der aktuellen Policy nicht festgestellt; ein ausnutzbares XSS wurde im Review nicht nachgewiesen.
- **Konkrete Funde aus R07:** MinIO-XML-Substitution mindestens mit SDK 8.6.0 beheben; Bouncy Castle mindestens 1.84 prüfen. CKEditor-Advisories zur Zwischenablage und General HTML Support sowie lodash-es-Funde bearbeiten. Die Templates enthalten freizügige HTML-Konfiguration; die tatsächlich aktiven Plugins und das gebündelte JavaScript müssen im Browser geprüft werden. Ein Maven-Override ersetzt keinen bereits gebündelten Editor-Code. Einzelbewertungen und korrigierte Versionen stehen in [dependencies.md](dependencies.md).
- **Abnahme:** Sanitizer-Regressionstests bestehen. Editor, Speichern, HTMX-Navigation und statische Ressourcen funktionieren im Browser. Bestehende Inhalte bleiben nutzbar. Upload und Download funktionieren mit dem aktualisierten SDK.
- **Umgesetzt:** HTML Sanitizer 20260313.1, MinIO SDK 9.0.3 mit Bouncy Castle 1.84 und explizitem OkHttp-JVM-Artefakt 5.3.2, Commons IO 2.22.0 und HTMX 2.0.10. Bootstrap 5.3.8 und Icons 1.13.1 geprüft und beibehalten. Ungenutztes jQuery, jsTree, Font Awesome, Mustache und Hyperscript sowie die fehlerhafte Anforderung einer alten HTMX-Erweiterung entfernt.
- **Editor:** Den alten CKEditor-Classic-Build durch Tiptap 3.31.3 mit MIT-lizenzierten Erweiterungen und DOMPurify 3.4.15 ersetzt; die BSD-Projektlizenz bleibt bestehen. Gemeinsame Integration für Anlegen und Bearbeiten mit HTML-Speicherung, Übernahme bestehender Tabellen, Links, Bilder und unterstützter Formatierungen. Formularfeld und bereits erfasste HTMX-Parameter werden vor dem Senden synchronisiert; Fragmentwechsel räumen Editorinstanzen auf. Details und Funktionsumfang stehen in [editor.md](editor.md).
- **Reproduzierbarer Build:** Maven installiert Node 24.21.0 und npm 11.6.2 lokal und baut das Editor-Bundle mit `npm ci` aus dem versionierten Lockfile. JavaScript, CSS und die Lizenztexte der enthaltenen Pakete werden ins JAR übernommen. Haupt- und Testkompilierung verwenden getrennte `javac`-Prozesse. Die CI-Konfiguration installiert die Linux-Systemabhängigkeiten für Chromium.
- **Geprüft:** Vollständiger Wrapper-Build mit `clean verify` und abschließendem `verify`: **BUILD SUCCESS**, insgesamt **164 Tests erfasst, 154 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. Zehn Sanitizer-Fälle prüfen schädliches HTML und den Erhalt unterstützter Formatierungen. Der erweiterte JAR-Test prüft mit echtem Chromium Seitenerstellung, drei HTMX-Bearbeitungs-/Speicherzyklen, bestehende Tabellen, Absatzfarben, Ausrichtung, Links und Bilder, schädlichen Zwischenablageinhalt sowie Multipart-Upload und bytegleichen Download gegen isolierte MariaDB-/MinIO-Container. JavaScript-Fehler und fehlerhaft geladene Skripte/Stylesheets werden geprüft; der Editor-Screenshot wurde zusätzlich visuell kontrolliert.
- **Sicherheitsprüfung:** Der OSV-Scan umfasst nun auch das Frontend-Lockfile einschließlich Buildwerkzeugen und optionalen Plattformpaketen. **267 Paketversionen geprüft, keine bekannten Advisories, Exitcode 0**. Die zehn Zuordnungen zu neun Advisories aus R07 sind durch Updates beziehungsweise Entfernung der betroffenen Pakete behoben; keine Funde werden unterdrückt. Scanverfahren und Grenzen stehen in [dependencies.md](dependencies.md).
- **Verbleibende Einschränkungen:** Gehostete CI, weitere Browser, Mobilgeräte und vollständige Barrierefreiheit wurden nicht geprüft. Nicht unterstütztes Spezial-HTML kann beim Bearbeiten normalisiert werden; repräsentative eigene Bestandsinhalte sind vor dem Release zu prüfen. Der MinIO-Server bleibt eine festgelegte Kompatibilitätsfixture. Storage-Fehlerfälle, Image-/CI-Plugin-Prüfungen, die zehn deaktivierten Tests sowie Betrieb und Wiederherstellung bleiben R11–R14. Dieser Stand ist noch keine Produktionsfreigabe.

## 3. Datenintegrität und Anwendungscode

### R09 – Schreibvorgänge atomar machen

- [x] Erledigt am 12. September 2026
- **Befund:** Beim Bearbeiten werden Seiteninhalt, Labels und Berechtigungen noch in getrennten Transaktionen gespeichert. Ein später Fehler kann teilweise gespeicherte Änderungen hinterlassen. Die Neuerstellung über UI und REST ist seit R05 bereits gemeinsam transaktional abgesichert.
- **Umsetzung:** Zusammengehörige Änderungen in transaktionale Anwendungsservices verschieben; Auditfelder mit dem tatsächlichen Benutzer befüllen. Dateiablage und Metadaten benötigen eine definierte Fehlerbehandlung, da ein Object Store nicht an der Datenbanktransaktion teilnimmt.
- **Abnahme:** Ein Fehler beim Speichern von Labels oder Rechten rollt den gesamten fachlichen Datenbankvorgang zurück. Uploadfehler erzeugen keine als erfolgreich angezeigten, unvollständigen Dateien. Auditfelder sind korrekt.
- **Umgesetzt:** `PageEditingService` prüft Bearbeitungsrechte und speichert Seiteninhalt, Änderungs-Audit, Labels sowie alle über das Formular gesendeten Rechteänderungen in einer Transaktion. Ungültige Rechtelöschungen werden abgelehnt; neue Rechte werden auch bei Lücken in den Formularindizes verarbeitet. Lokale Rechte bleiben Administratoren vorbehalten. Erstellungsdaten, Elternseite und die im Formular nicht bearbeitete Zeitplanung/Aktivierung bleiben erhalten. REST-Updates laufen ebenfalls über den Service und übernehmen Benutzer-ID und Änderungszeit vom Server; die Antwort enthält die tatsächlichen Auditwerte.
- **Dateien:** `FileUploadService` verbindet UI- und REST-Upload. Vor dem ersten Schreiben werden alle Dateien eines Requests geprüft; sämtliche Metadaten eines Batches werden gemeinsam committet oder zurückgerollt. Die Auditfelder verwenden die aktuelle Benutzer-ID beziehungsweise `NULL` für Gäste. Dateistreams werden geschlossen. Der lokale Treiber schreibt zunächst temporär und veröffentlicht nur vollständige Dateien durch atomare Verschiebung. Fehlerdetails werden nicht mehr an die UI-Uploadfehlermeldung angehängt. Datei- und Rechte-Mapper erhalten anonyme Auditwerte als `NULL`.
- **Fehlerregel für Storage:** Bereits vollständig gespeicherte Objekte können nach einem Datenbankfehler ohne Referenz zurückbleiben. Sie werden nicht als Anhänge veröffentlicht und beim Rollback nicht automatisch gelöscht, weil dieselben Hash-Objekte parallel oder von bestehenden Anhängen verwendet werden können. Sichere Bereinigung und weitere Storage-Härtung bleiben R11. Die Regel und ihre Betriebsgrenzen sind in [transactions.md](transactions.md) dokumentiert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, insgesamt **179 Tests erfasst, 169 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. 15 neue Fälle prüfen unter anderem Rollback nach tatsächlicher Labelersetzung und mehreren Rechteänderungen, nicht zugehörige Rechte-IDs, vollständige erfolgreiche Bearbeitung, echte Auditidentität, Batch-Rollback bei Speicher- und Datenbankfehlern, Validierung vor dem ersten Upload, Gast-Audit und unterbrochenes lokales Schreiben mit erfolgreichem Wiederholen. HTTP-Tests decken zusätzlich gefälschte Auditwerte, lückenhafte Formularindizes und Batch-Validierung ab. Der bestehende JAR-/Chromium-Test mit MariaDB und MinIO besteht weiterhin. `git diff --check` ohne Fehler.
- **Testgrenzen:** Datenbank-Rollback wird gegen echte MariaDB mit transaktionalen Spring-Proxys geprüft; Storage-Fehler werden mit dem lokalen Treiber gezielt ausgelöst. MinIO-Fehler, Prozessabbruch während eines Commits, gehostete CI, sichere Objektbereinigung und umfassende Parallelitätstests sind nicht abgedeckt. Atomare lokale Veröffentlichung benötigt Unterstützung durch das Speicherdateisystem. Veraltete Bearbeitungsstände werden weiterhin erst in R15 erkannt. Keine Schemaänderung; keine Produktionsfreigabe.

### R10 – Validierung, Fehlerfälle und Suchabfragen verbessern

- [x] Erledigt am 12. September 2026
- **Befund:** Der Inhaltsfilter verwendet `:description`, bindet aber `content`. Validierung und Fehlerantworten sind uneinheitlich; Suche lädt unbeschränkt Ergebnisse und prüft Rechte anschließend einzeln.
- **Umsetzung:** SQL-Parameterfehler beheben; Eingaben und Seitengrößen begrenzen; konsistente 400/403/404-Antworten vorsehen; keine internen Exception-Texte ausgeben; Suche paginieren und unnötige Einzelabfragen reduzieren. Berechtigungen müssen vor der fachlichen Pagination berücksichtigt werden.
- **Abnahme:** Inhaltsfilter funktioniert. Ungültige Eingaben und fehlende Datensätze ergeben kontrollierte Antworten. Suchergebnisse bleiben berechtigungskonform und sind bei repräsentativer Datenmenge begrenzt und ausreichend schnell.
- **Umgesetzt:** Der Inhaltsfilter bindet jetzt den korrekten SQL-Parameter. Seitenlisten und Suche verwenden eine gemeinsame SQL-Auswahl sichtbarer Seiten einschließlich dynamischer Vererbung, Gruppen-/Gastrechten und Administratorausnahme. Rechte werden vor Pagination und Ausgabe geprüft; nicht lesbare Eltern-IDs werden in derselben Abfrage ausgeblendet. Zusätzliche Rechte-/Dateiabfragen pro Treffer entfallen. Der neue Changeset `1.0.9-read-query-indexes` ergänzt Indizes für Eltern-/Vererbungs- und Gruppenmitgliedschaftsabfragen; historische Changesets bleiben unverändert.
- **Suche und Grenzen:** Die Suche umfasst Titel und Inhalt, liefert 20 sichtbare Treffer je Fenster und nutzt einen weiteren Treffer für die Vor-/Zurück-Navigation mit HTMX und normalen Links. Auszüge werden als kurzer Text ausgegeben. Leere Begriffe lesen keine Seiten; SQL-Wildcards in Suchtexten werden als normale Zeichen behandelt. REST-Listen für Seiten, Benutzer und Gruppen verwenden standardmäßig 50 und höchstens 100 Einträge, Offset höchstens 100.000 und eine feste ID-Sortierung. Namen, Inhalte, Labels und Suchfilter erhalten dokumentierte Grenzen; ungültige Kalendertage und umgekehrte Datumsintervalle werden abgelehnt.
- **Fehlerantworten:** Gemeinsame MVC-Behandlung mit 400/403/404/409/500 und neutralen Problem-Detail-Antworten. Interne Exception-Texte werden auch aus den Benutzer-/Gruppenauswahllisten entfernt. Fehlende Admin-Datensätze und nicht zugehörige Rechte-IDs werden kontrolliert behandelt; fehlende Seitenrechte führen zu 403. Fehlgeschlagene HTMX-Requests zeigen eine Fehlermeldung, ohne Formular und nicht gespeicherte Eingaben zu ersetzen. Details und Kompatibilitätsänderungen stehen in [search-and-validation.md](search-and-validation.md).
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, insgesamt **210 Tests erfasst, 200 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. Der Testsatz wächst um 31 Fälle. Die SQL-Policy stimmt bei Gästen, Benutzern, Gruppen, Administratoren, inaktiven/unbekannten Konten sowie mehrstufiger, lokaler und beschädigter Vererbung mit der Einzelprüfung überein. Pagination, verborgene Eltern, Inhaltsfilter und eine einzelne Listenabfrage sind gegen MariaDB geprüft. Eine Fixture mit 5.000 Seiten liefert auch Treffer hinter vielen privaten Seiten; der gezielte lokale Lauf benötigte 26 ms für das Ergebnisfenster. HTTP-Tests prüfen Eingabe-/Datumsgrenzen, fehlende Datensätze und Fehlerantworten ohne technische Details. Der JAR-/Chromium-Test prüft zusätzlich ungültiges Speichern mit erhaltenem Editorinhalt sowie Suchnavigation zwischen 20 und 2 Treffern. Neuinstallation, Upgrade und bestehende Sicherheits-/Storage-Tests bestehen weiterhin. `git diff --check` ohne Fehler.
- **Verbleibende Einschränkungen:** Die Zeitmessung ist kein Lasttest und keine Produktionszusage. Teilzeichenfolgensuche kann weiterhin große Datenbankbereiche lesen; sehr große Bestände benötigen gegebenenfalls einen Suchindex. MariaDBs konfigurierte Rekursionsgrenze gilt für tiefe Hierarchien. Offset-Pagination bietet bei parallelen Änderungen keinen festen Snapshot über mehrere Requests. Seitenleisten und Datei-/Kommentarlisten sind von dieser Suchpagination nicht erfasst. Ein abgelehnter Seitenabruf bestätigt die Existenz einer geschützten ID weiterhin nicht; auch unbekannte IDs können deshalb 403 erhalten. Gehostete CI, Betrieb und Produktionsfreigabe bleiben offen.

### R11 – Speichertreiber und Uploads absichern

- [x] Erledigt am 12. September 2026
- **Befund:** Auch bei `storage.driver=file` wird MinIO initialisiert und kontaktiert. Uploads verwenden MD5 zur Inhaltsadressierung und lesen die Datei zum Hashen vollständig in den Speicher. Audit-Benutzer, Batch-Metadatentransaktion und atomare lokale Veröffentlichung sind seit R09 korrigiert; nach Fehlern können unreferenzierte Objekte beziehungsweise nach Prozessabbruch temporäre Dateien zurückbleiben.
- **Umsetzung:** Storage-Beans bedingt aktivieren; lokale Speicherung ohne MinIO ermöglichen; Streaming und geeignetes Hashverfahren mit Bestandskompatibilität vorsehen; Dateinamen, Downloadheader und Uploadgrenzen sauber behandeln. Gleichzeitige Uploads und fehlgeschlagene Schreibvorgänge berücksichtigen; eine sichere Bereinigung unreferenzierter Objekte und temporärer Uploadreste festlegen.
- **Abnahme:** Dateispeicher startet ohne MinIO-Konfiguration und Netzwerkzugriff auf MinIO. Beide Treiber bestehen Upload-/Downloadtests einschließlich Grenz- und Fehlerfällen. Bereits gespeicherte Dateien bleiben lesbar.
- **Umgesetzt:** Ausschließlich der konfigurierte Treiber wird erzeugt. Neue Uploads verwenden SHA-256 mit begrenztem Lesepuffer und temporärer Datei; die tatsächliche Streamlänge wird geprüft. Changeset `1.0.10` erweitert die Schlüsselspalte und erlaubt vollständige Unicode-Dateinamen. MD5-Bestandsobjekte bleiben unverändert lesbar. Standardgrenzen sind 25 MiB pro Datei, 100 MiB pro Request und zehn Dateien, konfigurierbar über Umgebungsvariablen.
- **Downloads und Fehler:** Basisnamen statt Client-Pfaden, validierte Metadaten, UTF-8-Attachmentheader, `nosniff` und private/no-store. Beide Treiber begrenzen Objektschlüssel; lokale symbolische Objektdateien werden abgelehnt. Fehlende Objekte ergeben 404, Speicherzugriffsfehler 503. MinIO verschluckt Zugriffs-/Bucketfehler nicht mehr und verwendet begrenzte Netzwerk-Timeouts. Abgebrochene Downloads erhalten keinen angehängten Fehlertext. Gleichzeitige lokale Veröffentlichungen desselben Inhalts funktionieren auch unter Windows.
- **Bereinigung und Betrieb:** [storage.md](storage.md) beschreibt Treiber, Grenzen, temporären Platzbedarf, Upgrade und eine manuelle Wartungsprozedur mit gestoppten Writern, sämtlichen Datenbankreferenzen einschließlich gelöschter Anhänge sowie Backup und Quarantäne. Kein Löschen gemeinsamer Hash-Objekte beim Rollback. Ein automatischer Garbage Collector ist nicht implementiert; die praktische Restore-Abnahme bleibt R14.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 238 Tests erfasst, davon **228 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. Neue Tests prüfen beide Treiber mit 11-MiB-Dateien und parallelem Schreiben, fehlende Objekte/Buckets, Uploadgrenzen und tatsächliche Byteanzahl, Unicode-/Headerbehandlung und unterbrochene Downloads. MariaDB prüft Legacy-Kompatibilität, parallele Metadatentransaktionen und unveränderte Bestandsreferenzen nach der Migration. Der JAR-Test startet zusätzlich mit lokalem Speicher trotz ungültiger MinIO-URL und prüft Upload/Download sowie HTTP 413. `git diff --check` ohne Fehler.
- **Testgrenzen:** Kein Nachweis für harte Prozessabbrüche, globale Ressourcenquoten oder sämtliche S3-Ausfälle. Produktive Last, Storage-Dienst, Deployment, gehostete CI und praktisch erprobte Wiederherstellung bleiben R12–R14. Die zehn bereits deaktivierten Tests bleiben R13; dieser Stand ist noch keine Produktionsfreigabe.

## 4. Betrieb und Release-Freigabe

### R12 – Produktionskonfiguration und Lieferprozess herstellen

- [x] Erledigt am 12. September 2026
- **Umsetzung:** Produktionsprofil mit verpflichtenden Zugangsdaten, eingeschränktem Datenbankbenutzer und aktivem Template-Cache erstellen; HTTPS-/Proxy- und Cookie-Konfiguration dokumentieren und testen. Container als unprivilegierten Benutzer betreiben, Images versionieren und Datenbank-/Storage-Ports nur gezielt freigeben. CI-Prüfung von Veröffentlichung trennen: PRs veröffentlichen keine Images; Releases stammen aus freigegebenen Branches beziehungsweise Tags.
- **Storage-Entscheidung:** Dokumentierter Standard ist eine einzelne Instanz mit lokalem Dateispeicher auf einem persistenten Volume. Für mehrere Instanzen bleibt ein gemeinsam verfügbarer, gepflegter S3-Dienst gesondert auszuwählen und zu prüfen. Der MinIO-Container bleibt ausschließlich Entwicklungs-/Testfixture.
- **Abnahme:** Dokumentierter Start in einer frischen Umgebung; fehlende Pflichtkonfiguration führt zu verständlichen Fehlern. CI prüft PRs ohne Registry-Zugangsdaten und veröffentlicht nur freigegebene Builds. Storage-Entscheidung und Betriebsvoraussetzungen sind dokumentiert.
- **Umgesetzt:** Produktionsprofil mit frühen Prüfungen für Datenbankzugänge und unsichere Overrides, aktivem Template-Cache, Secure-/HttpOnly-/SameSite-Sitzungscookies und begrenztem Proxy-Vertrauen. Liquibase erhält eine eigene Datenbankverbindung; Laufzeit und Bootstrap funktionieren mit ausschließlich DML-Rechten. Hibernate protokolliert im Produktionsprofil keine Verbindungsübersicht mit möglichen Passwortparametern mehr.
- **Container und Betrieb:** Temurin-JRE mit vollständiger Version und Digest, UID/GID 10001 statt root und begrenzter Build-Kontext. Separates Produktions-Compose mit verpflichtenden Zugangsdaten, eigenem Datei-Volume, nur lesbarem Root-Dateisystem, begrenztem temporärem Speicher und ohne veröffentlichten Datenbankport. Entwicklungs-Compose verwendet feste Imageversionen, Loopback-Ports und keine Vorgabepasswörter. [production.md](production.md) und `deploy/` beschreiben Ersteinrichtung, Rechte, HTTPS/Proxy, Start und Neustart.
- **Lieferprozess:** PRs und `master` werden ohne Registry-Geheimnisse geprüft. Nur gültige Versionstags auf Commits aus `master` erreichen nach erfolgreichem Verify den separaten Publish-Job. Dieser verwendet das bereits geprüfte Image als Artefakt und veröffentlicht Versions-/Commit-Tags. Actions sind auf vollständige SHAs festgelegt. Die Umgebung `release`, Reviewer, Tag-/Branch-Schutz und ihre Registry-Secrets müssen im Repository eingerichtet werden; diese externen Einstellungen wurden nicht verändert.
- **Geprüft:** `.\mvnw.cmd -B --no-transfer-progress verify`: **BUILD SUCCESS**, 250 Tests erfasst, davon **240 erfolgreich und 10 bereits zuvor deaktiviert**, keine Fehler. Die neuen Prüfungen umfassen Produktionskonfiguration, HTTPS/Cookies/HSTS, Proxy-IP-Ketten, verweigerte DDL im Laufzeitkonto und fehlende Passwortparameter im Startlog. Dockerimage erfolgreich gebaut; das isolierte Compose-Skript bestand Neuinstallation, UID-, Dateisystem-/Volume- und Datenbankrechteprüfung sowie Neustart und Logprüfung. Workflow mit actionlint 1.7.12 und Shellskripte syntaktisch geprüft. `git diff --check` ohne Fehler. Entbehrliche Testcontainer und ihre Volumes wurden entfernt.
- **Grenzen:** Keine gehostete CI-Ausführung, Veröffentlichung oder Konfiguration einer echten Domain. Migrationszugangsdaten bleiben für Liquibase beim Start im Prozess; es gibt noch keinen separaten Migrationsjob. Die vollständige Produktionsfreigabe, zehn deaktivierte Tests, Monitoring, produktive Last sowie Backup-/Restore-Abnahme bleiben R13–R15.

### R13 – Integrationstests und Betriebsüberwachung ergänzen

- [x] Erledigt am 12. September 2026
- **Umsetzung:** Die beiden deaktivierten Integrationstestklassen ersetzen oder reparieren und aktivieren; isolierte MariaDB-/Storage-Tests, beispielsweise mit Testcontainers, etablieren. Echten Login, Rollen und Objektberechtigungen, Kommentare, Sterne, Labels, Dateien sowie Neuinstallation und Upgrade testen. Health-/Readiness-Prüfungen, brauchbare Logs und erforderliche Metriken ergänzen; Management-Endpunkte absichern.
- **Abnahme:** Tests benötigen keine private lokale Konfiguration oder produktiven Dienste. Frische Installation und Upgrade laufen automatisiert. Ausfall von Datenbank oder gewähltem Storage wird erkennbar; sensible Managementinformationen sind nicht öffentlich.
- **Integration:** Die beiden deaktivierten Testklassen sind durch aktive Tests mit vollständigem Spring-Kontext, entbehrlicher MariaDB, lokalem Dateispeicher, tatsächlichem Login/CSRF und JDBC-Sitzungen ersetzt. Sie prüfen unter anderem Gruppenmitgliedschaft und Entzug, Rechte/Vererbung, atomare Bearbeitung samt Labels und Rechteänderungen, Kommentare/Eigentümer, persönliche Sterne und berechtigungskonforme Dateizugriffe. Testcontroller der Security-Einzeltests werden ausdrücklich isoliert importiert. Neuinstallation und Upgrade bleiben durch die bestehenden Datenbanktests abgedeckt.
- **Überwachung:** Boot Actuator liefert nur statusbezogene öffentliche Health-, Liveness- und Readiness-Antworten. Eine eigene zustandslose Filterkette hält Probes unabhängig vom Sitzungsspeicher. Readiness umfasst Datenbank und ausgewählten Storage; Liveness bleibt unabhängig von deren Verfügbarkeit. Die Abhängigkeitsproben verwenden begrenzte Netzwerk-/Poolwartezeiten, zwei Sekunden Cache, feste Status-Gauges und Logs nur bei Zustandswechsel. Metriken verlangen aktuelle Administratorrechte; sensible und schreibende Endpunkte sowie JMX-Exposition sind abgeschaltet. Das Containerimage besitzt einen Readiness-Healthcheck.
- **Nachweise:** `.\mvnw.cmd -B --no-transfer-progress clean verify`: **BUILD SUCCESS**, **256 Tests erfolgreich, keine Fehler und keine übersprungenen Tests**. Der JAR-/HTTPS-Test prüft echte pausierte Datenbank-/MinIO-Container und ein verschobenes lokales Speicherverzeichnis samt DOWN/503, weiterhin UP bei Liveness und erfolgreicher Erholung. Probes funktionieren auch mit bestehendem Login-Cookie, verändern es nicht und erhalten die Anmeldung nach der Erholung. Das finale Dockerimage besteht den isolierten Compose-Test einschließlich Neuinstallation, Rechteprüfung, Healthcheck und Neustart; Testcontainer und ihre Volumes wurden entfernt. Shellsyntax und `git diff --check` sind geprüft. [monitoring.md](monitoring.md) beschreibt Endpunkte, Metriken, Logs, Alarmierung und Grenzen.
- **Grenzen:** Externe Alarmierung, Dashboard/automatisiertes Scraping und produktive Schwellenwerte sind noch einzurichten. Die S3-Probe prüft Bucket-Zugriff, nicht Schreibrecht oder Vollständigkeit aller Objekte. Ein blockiertes Netzwerkdateisystem hat keinen eigenen harten Probe-Timeout. Gehostete CI, Lastmessung, praktische vollständige Wiederherstellung und endgültige Release-Freigabe bleiben offen beziehungsweise R14–R15.

### R14 – Wiederherstellung und Release erproben

- [x] Umgesetzt und lokal geprüft am 13. September 2026; externe Release-Freigabe weiterhin ausstehend
- **Umsetzung:** Backup von Datenbank und Dateien, Wiederherstellung, Upgrade und Rückkehr zur vorherigen Version dokumentieren. Datenkonsistenz zwischen Datenbank und Storage berücksichtigen. Release-Version, Konfigurationsbeispiele und Betriebsanleitung vervollständigen; benötigte Beispieldateien versionieren.
- **Abnahme:** Restore in eine leere Umgebung wurde praktisch durchgeführt; Inhalte, Rechte und Anhänge sind nutzbar. Upgrade und dokumentierter Rollbackweg wurden mit repräsentativen Bestandsdaten getestet. Release-Artefakt ist reproduzierbar zuordenbar, Tests und Sicherheitsprüfung sind bestanden und alle verbleibenden Einschränkungen dokumentiert.
- **Sicherung und Restore:** `deploy/recovery.sh` sichert bei gestoppter Anwendung die Datenbank und das gesamte lokale Datei-Volume gemeinsam, ergänzt Image-/Datenbankidentität und SHA-256-Prüfsummen und kennzeichnet unvollständige Backups. Restore prüft die Sicherung vor dem Import und akzeptiert ausschließlich eine leere Datenbank und ein leeres Datei-Volume. Bestehende Daten werden nicht gelöscht; die Anwendung wird nicht automatisch gestartet. [recovery.md](recovery.md) beschreibt Wartungsfenster, vertrauliche Sicherungen, leere Zielumgebung, Abnahme und Fehlerfälle.
- **Upgrade und Rückkehr:** Der separat gebaute feste R13-Commit `7b85fa137c44b282441b47eb3d1d1f8c3f629e4d` dient als Vorgängerversion. Drei isolierte Compose-Projekte prüfen die gemeinsame Sicherung, den Restore mit dem neuen Kandidaten und die Rückkehr mit altem Image plus Vor-Upgrade-Snapshot. Konten, öffentliche/private Seiten, Gruppenrechte, Labels, Kommentare, Sterne und bytegleiche Anhänge bleiben nutzbar; Änderungen nach dem Snapshot werden beim Rollback verworfen. R14 fügt keine neue Schemamigration hinzu; historische Upgrades bleiben zusätzlich durch die Java-Migrationstests abgedeckt.
- **Release-Nachweis:** Maven-Version `1.0.0-rc.1`, feste Archivzeit und eingebettete Build-/Revisionsdaten; OCI-Labels und `release-manifest.json` verbinden Version, Commit, Arbeitskopiestatus, JAR-SHA-256 und Image-ID. Die Manifestprüfung vergleicht auch das JAR im Container bytegenau mit dem gebauten Artefakt. Abweichende Release-Tags und veränderte Arbeitskopien werden abgelehnt. Die CI-Konfiguration ergänzt Restore-/Rollbackprüfung, den bestehenden OSV-Scanner und archiviert Manifest/Scanbericht mit dem geprüften Image. [release.md](release.md) hält Freigabe und Grenzen fest; es wurde nichts getaggt oder veröffentlicht.
- **Geprüft:** Vollständiges `clean verify` mit übergebener Git-Revision: **BUILD SUCCESS, 256 Tests erfolgreich, keine Fehler oder übersprungenen Tests**. Kandidatenimage und separate R13-Baseline gebaut. Produktions-Compose besteht Start und Neustart; die vollständige Backup-/Upgrade-/Rollbackkette besteht einschließlich Ablehnung laufender Writer, beschädigter Sicherungen, befüllter Datei-Volumes und Datenbanken. **277 Paketversionen ohne bekannte Advisories** beim erneuten OSV-Scan. Versions-/Arbeitskopieablehnung, Shell-/JavaScript-Syntax, Workflow mit actionlint 1.7.12 und `git diff --check` geprüft. Testprojekte und ihre Volumes entfernt.
- **Grenzen:** Referenzbetrieb mit lokalem Dateispeicher und MariaDB 12.2.2; kein S3-Restore, beliebiger historischer Binär-Downgrade oder gemischter Schreibbetrieb. Keine produktive Last-/RPO-/RTO-Messung, vollständige Container-OS-Sicherheitsprüfung, gehostete CI, Registry-Veröffentlichung oder Einrichtung externer Betriebsfreigaben. Der Kandidat stammt noch aus einer als verändert markierten Arbeitskopie. R15 und die konkrete Betriebsabnahme bleiben vor Produktionsfreigabe erforderlich.

## 5. Mehrbenutzerbetrieb und weitere Verbesserungen

### R15 – Bearbeitungskonflikte und Versionshistorie

- [x] Umgesetzt und lokal geprüft am 13. September 2026
- **Umsetzung:** Gleichzeitiges Bearbeiten mittels Versionsprüfung erkennen; vorhandene `page_history`-Struktur zu einer nutzbaren Historie mit Wiederherstellung ausbauen. Löschverhalten einschließlich Unterseiten und zugehöriger Dateien ausdrücklich definieren.
- **Abnahme:** Veraltete Bearbeitungsstände überschreiben neue Inhalte nicht stillschweigend. Frühere Versionen lassen sich berechtigungskonform anzeigen und wiederherstellen. Löschen hinterlässt keine unerwartet beschädigte Hierarchie.
- **Konflikte:** Formulare und REST-Änderungen übertragen die geladene Seitenrevision. Die Datenbank prüft sie unter einer Sperre; veraltete Stände ergeben 409, fehlende Revisionen 428. Lokale Freigabeänderungen und Wechsel der Vererbung invalidieren ebenfalls offene Formulare. Gleichzeitiges Speichern einschließlich MariaDBs `ER_CHECKREAD` wird kontrolliert abgelehnt. Der HTMX-Editor samt eigenem Entwurf bleibt nach einem Konflikt erhalten; automatisches Zusammenführen ist nicht enthalten.
- **Historie:** Vor jeder Inhaltsänderung, Löschung oder Wiederherstellung werden Name, Inhalt, bisherige Seitendaten und Labels atomar gesichert. `History` bietet jeweils 50 Versionen und eine bereinigte Vorschau. Nur aktuelle Bearbeitungsrechte erlauben den Zugriff. Restore übernimmt Name, Inhalt und bekannte Labels; heutige Freigaben, Position und Anhänge bleiben erhalten. Die neue Migration `1.0.11-page-revisions` bewahrt alte Historieneinträge und kennzeichnet deren unbekannte Labels. Bereits gelöschte Altseiten erhalten einen wiederherstellbaren Ausgangsstand.
- **Löschen:** Seiten mit nicht gelöschten Unterseiten werden nicht gelöscht; paralleles Anlegen und Löschen wird über die Elternsperre abgesichert. Gelöschte Seiten und ihre Dateireferenzen bleiben gespeichert, Downloads sind gesperrt. Administratoren können über `Deleted pages` zuerst Eltern und danach Kinder wiederherstellen. Der pauschale REST-Löschaufruf ist deaktiviert; Änderungen des Löschflags müssen über die vorgesehenen Lösch-/Restore-Vorgänge erfolgen.
- **Kandidat und Kompatibilität:** Version `1.0.0-rc.2`. [page-history.md](page-history.md) beschreibt Oberfläche, REST-Revisionen, Migration und Grenzen. Vor dem Upgrade sind alte Writer zu stoppen; bisherige API-Clients und offene Formulare benötigen die neue Revision. Versionen und gelöschte Objekte werden noch nicht automatisch ausgedünnt. Aufbewahrung, Lastmessung und externe Betriebsfreigabe bleiben erforderlich.
- **Geprüft:** Abschließendes `.\mvnw.cmd -B --no-transfer-progress -Dbuild.revision=<Git-Revision> verify`: **BUILD SUCCESS, 265 Tests erfolgreich, keine Fehler oder übersprungenen Tests**. Neue MariaDB-/HTTP-Fälle prüfen konkurrierende Schreibvorgänge, Lösch-/Erstellungsrennen, veraltete und fehlende Revisionen, aktuelle Rechte, CSRF, fremde Historien-IDs, Rollback, bereinigte Altinhalte und Dateizugriff nach Wiederherstellung. Migrationstests bewahren Althistorien und machen bereits gelöschte Seiten wiederherstellbar. Chromium prüft zwei Editortabs mit unverändert erhaltenem Entwurf sowie Historienvorschau und Restore; die neue Ansicht wurde visuell geprüft. Kandidatenimage, bytegleiche JAR-Zuordnung sowie Produktionsstart und Neustart bestehen. Die Backup-/Upgrade-/Rollbackkette mit festem R13-Baseline-Image besteht einschließlich neuer Schemamigration und unveränderter Anhangbytes. Anschließend wurden nur noch die Abstände der Historienansichten angepasst und das endgültige JAR erneut vollständig sowie im Container geprüft. `git diff --check` ohne Fehler; Testprojekte und ihre Volumes entfernt.

- **Sicherheitsprüfung:** Erneuter OSV-Scan für den finalen Kandidaten: **277 Paketversionen, keine bekannten Advisories**. Dependency-Baum und Scanbericht liegen unter `target/`; die Abhängigkeiten wurden in R15 nicht geändert. Der Paketcheck ersetzt keinen vollständigen Container-OS-Scan.

## 6. Abschließende Release- und Betriebsprüfung

### R16 – Containerpakete prüfen und Betriebsabnahme vorbereiten

- [x] Umgesetzt und lokal geprüft am 13. September 2026; betriebliche Freigabe und Bewertung verbleibender Funde offen
- **Befund:** OSV erfasste Maven-/npm-Pakete, nicht die OS-Pakete des Anwendungsimages. Beim erneuten Paketieren mit neuer Git-Revision übernahm Docker Desktop außerdem ein altes, gleich großes JAR mit normalisiertem Dateizeitpunkt aus seinem Kontextcache. Die vorhandene Prüfsummenkontrolle erkannte und verwarf dieses Image.
- **Build:** `scripts/build-container.mjs` erneuert ausschließlich den Dateizeitpunkt des JARs auf dem Host, baut das Image und prüft anschließend die tatsächliche JAR-Kopie und Labels. Archivbytes bleiben unverändert. CI und Releaseanleitung verwenden den Helfer. Der saubere R15-Commit `cf013cb` wurde mit eingebetteter Revision paketiert und sein Container inklusive Neustart geprüft. Die 265 erfolgreichen Anwendungstests aus R15 bleiben der Nachweis für den unveränderten Java-Code; diese Neu-Paketierung übersprang die Tests ausdrücklich.
- **Imagescan:** Trivy `0.74.0` mit festem offiziellen Digest scannt ein lokal exportiertes Imagearchiv in einem entbehrlichen Container ohne Docker-Socket, Repository oder Betreiberkonfiguration. Frische Schwachstellendaten, OS-Inventar, Image-ID/Labels und Archivprüfsumme werden erfasst. HIGH/CRITICAL, unbekannte Schweregrade, nicht mehr unterstützte Systeme sowie unvollständige Scans blockieren die Veröffentlichung. Vier Policy-Tests prüfen insbesondere die Ablehnung hoher Funde ohne Fix und fehlender Inventare. CI archiviert auch Fehlerberichte; keine automatische Ausnahme.
- **Gefundene Korrektur:** Der erste Scan erfasste 108 OS-Pakete, 50 MEDIUM- und vier LOW-Paketbefunde. Für 18 mittlere Befunde in `libc6`, `libc-bin` und `locales` lag Ubuntu-Version `2.39-0ubuntu8.9` vor; das aktuelle gepinnte Temurin-Image enthielt noch `8.8`. Der Dockerbuild übernimmt das gezielte Paketupdate mit festen Versionen. Eine spätere aktualisierte, geprüfte Temurin-Basis kann diese zusätzliche Schicht ersetzen.
- **Betriebsabnahme:** [image-security.md](image-security.md) beschreibt Scan, Herstellerbewertungen, Grenzen und Korrektur. [operational-acceptance.md](operational-acceptance.md) enthält auszufüllende Angaben zu Zielsystem/Verantwortlichen, TLS, realen Arbeitsabläufen, Last, Alarmierung, Restore, RPO/RTO und Freigabe. Zielsystem, Domain und betriebliche Grenzwerte sind noch nicht festgelegt; das Protokoll bleibt ausdrücklich offen.
- **Geprüft:** Der neue Container enthält die gleiche JAR-Prüfsumme wie das paketierte Artefakt. Produktionsstart und Neustart sowie vollständiges Backup/Upgrade/Rollback mit R13-Baseline bestehen nach dem glibc-Update, einschließlich Konten, privaten Seiten, Gruppenrechten und bytegleichen Anhängen. Der abschließende Trivy-Scan erfasst 108 OS-Pakete: **32 MEDIUM, vier LOW, keine HIGH/CRITICAL/UNKNOWN**; alle 18 zuvor als behebbar ausgewiesenen Paketbefunde sind entfernt, kein verbleibender Fund weist im Scan einen verfügbaren Ubuntu-Fix aus. Vier Policy-Tests, JavaScript-Syntax, Workflowprüfung mit actionlint 1.7.12 und `git diff --check` bestehen. Berichte liegen in `target/image-audit*.json`; alte Vergleichsberichte unter `target/r16-before-image-audit*.json`. Entbehrliche Testcontainer und ihre Volumes wurden entfernt.
- **Grenzen:** Ein bestandener Schweregrad-Filter ist keine Produktionsfreigabe. Die 36 verbliebenen Paketbefunde benötigen eine dokumentierte betriebliche Bewertung und weitere Herstellerbeobachtung. Trivy bewertet hier das App-OS; JRE, Datenbank-/Proxyimages, Host und Konfiguration bleiben separat zu prüfen. Gehostete CI, Zielsystem und Freigabe wurden nicht eingerichtet. Die R16-Änderungen am Container und an den Prüfskripten sind noch nicht committet; das aktuelle Image ist entsprechend als Arbeitskopie markiert.

### R17 – Entbehrliche Containerpakete entfernen und Restbefunde bewerten

- [x] Umgesetzt und lokal geprüft am 13. September 2026; betriebliche Risikoentscheidung bleibt offen
- **Befund und Korrektur:** 24 der 36 verbliebenen Paketbefunde betrafen Expat. Die installierte Abhängigkeitskette führte ausschließlich über `libfontconfig1` und `fontconfig`. Der Servercode verwendet kein AWT/ImageIO- oder PDF-/Schriftrendering; Browserdarstellung und byteweise Dateispeicherung benötigen diese Pakete nicht. Der Dockerbuild entfernt gezielt diese drei Pakete ohne allgemeines `autoremove`. Der Deploymenttest verhindert ihre unbeabsichtigte Rückkehr. Eine spätere serverseitige Renderfunktion benötigt eine erneute Prüfung der nativen Abhängigkeiten.
- **Bewertung:** [container-findings.md](container-findings.md) ordnet die acht verbleibenden CVEs ihren zwölf Paketbefunden zu und verknüpft die Herstellerhinweise mit den untersuchten Voraussetzungen. Die Prüfung umfasst native Modusstrings, Perl-Prozessaufrufe, die tatsächlich verwendeten tar-Modi, JRE-/OS-zlib sowie fehlendes `systemd-journald` und `newuidmap`. Sie trennt konkrete Beobachtungen von nicht vollständig analysierten JRE-/JNI-Pfaden und erteilt keine betriebliche Risikoakzeptanz. Das Abnahmeprotokoll erhält einen eigenen Schritt für die Restbefunde; Scannerregeln und Ausnahmen bleiben unverändert.
- **Imagescan:** Frischer Trivy-Lauf mit unveränderter Policy: **105 OS-Pakete, acht MEDIUM- und vier LOW-Paketbefunde, keine HIGH/CRITICAL/UNKNOWN**. Expat ist aus dem endgültigen Paketbestand entfernt; die 24 zugehörigen Befunde entfallen. Die zwölf Restbefunde betreffen acht unterschiedliche CVEs. Vorher-/Nachher-Berichte liegen unter `target/r17-before-image-audit*.json` und `target/image-audit*.json`.
- **Geprüft:** Paketierung mit eingebetteter Git-Revision `935786a`, Containerbau und bytegleiche JAR-Zuordnung erfolgreich. Produktionsstart und Neustart einschließlich des neuen Paket-Abwesenheitstests bestehen. Die vollständige Backup-/Upgrade-/Rollbackkette mit festem R13-Baseline-Image besteht, einschließlich Konten, öffentlicher/privater Seiten, Gruppenrechten und bytegleichen Anhängen. Shellsyntax und `git diff --check` ohne Fehler. Entbehrliche Testprojekte und ihre Volumes sind entfernt. Das Prüfimage wurde aus der veränderten Arbeitskopie gebaut und ist im Manifest entsprechend markiert.
- **Grenzen:** Die restlichen Befunde bleiben sichtbar und benötigen die Entscheidung des Betreibers für die tatsächliche Umgebung. Kein umfassender Beweis, dass sämtliche transitiven nativen Funktionen unerreichbar sind. Java-Code und Maven-Abhängigkeiten wurden nicht geändert; die 265 erfolgreichen Anwendungstests aus R15 bleiben deren Nachweis. Zielsystem, Domain, gehostete CI, Last-/Alarmierungsprüfung und Produktionsfreigabe bleiben offen.

### R18 – MariaDB-LTS und Datenbankimage in die Releaseprüfung aufnehmen

- [x] Umgesetzt und lokal geprüft am 13. September 2026
- **Umsetzung:** Neue Produktionsinstallationen und sämtliche Java-Datenbanktests verwenden MariaDB 12.3.3 LTS mit festem Hersteller-Digest. Die Testklassen teilen eine gemeinsame Imagekonstante. `KR_DB_IMAGE` erlaubt die ausdrückliche Auswahl der gesicherten alten Version; Test- und Recovery-Skripte übernehmen diesen Wert nur aus ihrer eigenen Env-Datei. Bestehende Entwicklungscontainer und ihre Volumes werden nicht umgestellt.
- **Upgrade:** Der Recoverytest verwendet 12.2.2 als Quelle, importiert den logischen Snapshot in eine frische 12.3.3-Datenbank und kehrt mit altem App-Image plus Snapshot zu einer weiteren leeren 12.2.2-Umgebung zurück. Alle drei tatsächlichen Serverversionen werden geprüft. Das Backupmanifest erfasst zusätzlich die Datenbank-Imagereferenz. [recovery.md](recovery.md) beschreibt die Wahl der alten Version vor einem Compose-Start und den Umstieg ohne Wiederverwendung alter Datenbankdateien.
- **Imagescan:** Die CI scannt zusätzlich den gepinnten Datenbankstandard. Der Scanner löst ihn ohne Betreiberkonfiguration aus Compose auf und archiviert getrennte Berichte, auch bei Fehlern. Erstscan: **151 OS-Pakete, 26 MEDIUM, sieben LOW, keine HIGH/CRITICAL/UNKNOWN**. Zwölf mittlere glibc-Befunde haben verfügbare Korrekturen und bleiben ausdrücklich R19. [image-security.md](image-security.md) grenzt die Ubuntu-OS-Prüfung von der separaten MariaDB-Serverprüfung ab.
- **Geprüft:** Vollständiges Maven-`verify` mit Revision `a1d5fc3`: **BUILD SUCCESS, 265 Tests erfolgreich, keine Fehler oder übersprungenen Tests**, einschließlich JAR-/Browserprüfung auf dem neuen Datenbank-Digest. Testcontainers benötigt die Digest-Referenz ohne zusätzliches Versionstag; die gemeinsame Fixture berücksichtigt dies. Der finale Container `knowledgeroot:r18-local` besteht die bytegleiche JAR-Zuordnung, Produktionsstart und Neustart. Die vollständige Recoverykette bestätigt ausdrücklich **12.2.2 → 12.3.3 → 12.2.2**, unveränderte Konten/Rechte/Anhangbytes sowie Ablehnung laufender Writer, beschädigter Sicherungen und befüllter Ziele. Beide endgültigen Imagescans bestehen die unveränderte Schweregradregel; das App-Image bleibt bei **105 OS-Paketen, acht MEDIUM und vier LOW**. Vier Scanner-Policy-Tests, Shell-/JavaScript-Syntax, actionlint 1.7.12 und `git diff --check` bestehen. Berichte liegen in `target/r18-*.log`, `target/image-audit*.json` und `target/database-image-audit*.json`. Testprojekte und ihre Volumes sind entfernt; die beiden vorhandenen Entwicklungsdienste bleiben unverändert. R18 ist noch nicht committet; das Prüfimage ist im Manifest als Arbeitskopie markiert.
- **Grenzen:** Kein Upgrade vorhandener Nutzerdatenbanken und keine Produktionsfreigabe. MariaDB 12.3 wird laut [Hersteller](https://mariadb.com/docs/release-notes/community-server/12.3/12.3.3) bis Juni 2029 gepflegt. Individuelle Serverplugins/-konfigurationen, eigene Datenmengen und abweichende Images verlangen eine gesonderte Prüfung.

### R19 – Java-Wartungsrelease und verfügbare Datenbank-OS-Fixes übernehmen

- [x] Umgesetzt und lokal geprüft am 13. September 2026
- **Befund:** Das App-Image enthält Temurin 25.0.4+7; 25.0.4.1+1 enthält laut Hersteller zusätzliche Sicherheitskorrekturen. Das neue Archiv ist verfügbar, das entsprechende offizielle Docker-Tag fehlte am 13. September 2026. Im MariaDB-12.3.3-Image sind zwölf glibc-Paketbefunde mit Ubuntu-Version `2.39-0ubuntu8.9` behebbar.
- **Umsetzung:** Herstellerartefakte erneut prüfen, Java-Laufzeit mit verifizierter Herkunft aktualisieren und die verfügbaren Datenbank-OS-Fixes übernehmen. Bei eigenen Images Build, Digest-Zuordnung, Tests und Veröffentlichung durchgängig ergänzen; keine Updates beim Containerstart.
- **Abnahme:** Aktuelle JDK-/JRE-Version praktisch nachgewiesen; vollständiges Maven-Verify, Produktionsstart, Restore/Upgrade/Rollback und erneute getrennte OS-Scans bestehen. Restbefunde erneut dokumentieren. Gehostete CI und betriebliche Abnahme bleiben anschließend erforderlich.
- **Implementiert:** Temurin 25.0.4.1+1 wird aus offiziellen, je Architektur per SHA-256 geprüften Archiven in einer getrennten Docker-Buildstufe übernommen. Das alte JRE-Verzeichnis wird vollständig ersetzt; Downloadwerkzeuge gelangen nicht ins Laufzeitimage. Das zusätzliche MariaDB-Dockerfile aktualisiert beide glibc-Pakete mit festen Ubuntu-Versionen. Buildhelfer, Manifest, Compose-Tests und CI verwenden ein explizites App-/Datenbankimage-Paar; beide geprüften Images werden gemeinsam archiviert und erhalten getrennte Versions-/Commit-Tags. `KR_DB_IMAGE` ist verpflichtend. Das Manifest prüft neben beiden Labels auch Java-, MariaDB- und glibc-Versionen und entfernt veraltete Nachweise vor neuer Validierung.
- **Geprüft:** Vollständiges Maven-`verify` mit per SHA-256 geprüftem Windows-Temurin-JDK **25.0.4.1+1** und Revision `508ac87`: **BUILD SUCCESS, 265 Tests, keine Fehler oder übersprungenen Tests**. Die Java-Tests verwenden weiterhin den gepinnten MariaDB-12.3.3-Herstellerstand; die zusätzlichen Containerprüfungen verwenden das gepatchte Datenbankimage. Die endgültigen Images `knowledgeroot:r19-local` und `knowledgeroot:r19-database-local` bestehen Manifestprüfung, JRE-Ausführung, Produktionsstart/Neustart und die vollständige Kette **12.2.2 → gepatchtes 12.3.3 → 12.2.2** mit Konten, Rechten, bytegleichen Anhängen und den bestehenden Restore-Schutzprüfungen. Die veraltete geerbte `JAVA_VERSION`-Umgebungsvariable ist ebenfalls korrigiert und wird im Manifest geprüft. Nach dieser letzten Korrektur wurden Image-Paar, Deployment, Recovery und beide Scans erneut geprüft.
- **Artefaktkontrolle:** Temporäre Vergleichsimages mit korrekten Versions-/Revisionslabels, aber ungepatchter Datenbank beziehungsweise alter JRE werden ausdrücklich abgelehnt; dabei bleibt kein veraltetes Manifest zurück. Das gemeinsame Docker-Exportarchiv enthält beide endgültigen Images. Vier Scanner-Policy-Tests, JavaScript-/Shellsyntax, actionlint 1.7.12 und `git diff --check` bestehen. Die Adoptium-API bestätigt die in der CI gepinnte SemVer `25.0.4+101.0.LTS`; zusätzlich wird vor Maven die tatsächliche JDK-Version geprüft.
- **Endgültige Scans:** App: **105 OS-Pakete, acht MEDIUM und vier LOW**. Datenbank: **151 OS-Pakete, 14 MEDIUM und sieben LOW**. Keine HIGH/CRITICAL/UNKNOWN, zwölf behebbare Datenbankbefunde entfernt; die restlichen Berichte nennen keinen verfügbaren Fix. Beide Scan-Image-IDs stimmen mit dem endgültigen Release-Manifest überein. Nachweise liegen unter `target/r19-*.log`, `target/image-audit*.json`, `target/database-image-audit*.json` und `target/release-manifest.json`.
- **Grenzen:** Lokal erprobt sind Windows/x64 für Maven und Linux/amd64 für Container; arm64-Archive sind gepinnt, wurden aber nicht als laufendes Deployment abgenommen. Die App-Bewertung ist keine pauschale Bewertung der 21 Datenbank-Restbefunde. Zielsystem, Last-/Alarmierungsprüfung, gehostete CI, dauerhafte Artefaktablage und betriebliche Risikoentscheidung bleiben offen. Testprojekte, ihre Volumes und temporäre Negativtest-Images sind entfernt; vorhandene Entwicklungsdienste und globale Java-/IDE-Einstellungen blieben unverändert. R19 ist noch nicht committet; die Images sind als Arbeitskopie markiert. Kein Tag und keine Veröffentlichung.

### R20 – Datenbank-Restbefunde bewerten und entbehrliche Werkzeuge entfernen

- [x] Umgesetzt und lokal geprüft am 13. September 2026
- **Befund:** Für das Datenbankimage fehlte die eigenständige Bewertung der 21 verbleibenden Paketbefunde. Die App-Bewertung ist insbesondere wegen MariaDBs direkter Einbindung der OS-zlib nicht übertragbar. SQLite wird im Datenbankimage ausschließlich durch `gpg` benötigt; kein untersuchter Start-/Healthcheck-/Recoveryablauf verwendet diese Programme.
- **Umsetzung:** Der Dockerbuild entfernt genau `gpg` und `libsqlite3-0` ohne `autoremove`. `gpgv`, Paketquellen-Schlüssel und MariaDBs übrige Abhängigkeiten bleiben erhalten. Der Deploymenttest verhindert die Rückkehr beider Pakete und verlangt weiterhin `gpgv`. [database-findings.md](database-findings.md) bewertet alle verbleibenden CVEs anhand von Herstellerhinweisen, Paketabhängigkeiten, dynamischen Bibliotheken, vorhandenen Werkzeugen und den konkreten Betriebswegen. Die Bewertung unterscheidet fehlende konkrete Voraussetzungen von nicht vollständig untersuchten nativen Pfaden; Scannerregel und Ausnahmen bleiben unverändert.
- **Geprüft:** Neu-Paketierung mit Temurin 25.0.4.1+1 und Revision `49f1c1b`, gemeinsamer Imagebau und bytegleiche JAR-/Versionszuordnung bestehen. Die endgültigen Images `knowledgeroot:r20-local` und `knowledgeroot:r20-database-local` bestehen Produktionsstart/Neustart samt neuem Paket-Abwesenheitstest und die vollständige Backup-/Upgrade-/Rollbackkette **12.2.2 → 12.3.3 → 12.2.2**, einschließlich Konten/Rechten/Anhangbytes und Ablehnung beschädigter Sicherungen beziehungsweise befüllter Ziele. APT-Paketquellenprüfung mit strengem Fehlerabbruch und `apt-get check` bestehen nach der Entfernung; die zusätzlich geprüften sechs verbleibenden Pakete entsprechen den aktuellen Kandidaten der Paketquellen. Shellsyntax und `git diff --check` bestehen.
- **Endgültige Scans:** Datenbank: **149 OS-Pakete, 13 MEDIUM und sieben LOW**, insgesamt 20 Paketbefunde zu elf CVEs. Ein mittlerer SQLite-Befund entfällt. App unverändert: **105 Pakete, acht MEDIUM und vier LOW**. Keine HIGH/CRITICAL/UNKNOWN und keine verfügbaren Fixes in den verbleibenden Scanbefunden. Beide Scan-Image-IDs stimmen mit dem aktuellen Release-Manifest überein. Nachweise stehen in `target/r20-*.log`, `target/image-audit*.json`, `target/database-image-audit*.json` und `target/release-manifest.json`. Testprojekte und ihre Volumes sind entfernt; die vorhandenen Entwicklungsdienste blieben unverändert. R20 ist noch nicht committet; die Images sind als Arbeitskopie markiert.
- **Grenzen:** Keine Risikoakzeptanz für den Betreiber und keine Aussage zur Lückenfreiheit. Eigene GPG-/SQLite-Skripte sind nicht abgenommen; Perl und die Netzwerkkette bleiben wegen ihrer MariaDB-Abhängigkeiten erhalten. Java-Code und Maven-/npm-Abhängigkeiten wurden nicht geändert. Die 265 erfolgreichen Tests aus R19 bleiben deren Nachweis; R20 paketiert die aktuelle Revision ausdrücklich mit übersprungenen Java-Tests und prüft die geänderten Containerabläufe gesondert.

### R21 – Release-Nachweise eindeutig an Build und Images binden

- [x] Umgesetzt und lokal geprüft am 13. September 2026; R20 ist als `2f24ffa` committet
- **Befund:** Die bisherige Prüfung verglich Labels und JAR-Bytes, aber nicht den eingebetteten Build-Commit. Ein altes JAR konnte deshalb mit neuen Labels versehen werden. Die abschließende Manifestprüfung erforderte außerdem keine passenden OS-Scanberichte; deren korrekte Zuordnung hing allein von der Aufrufreihenfolge ab.
- **Umsetzung:** Vor Containerbuild und Manifestprüfung müssen eingebettete JAR-Version und -Revision zur POM und zum aktuellen Git-Commit passen. Der Scanner erfasst zusätzlich die SHA-256-Prüfsumme des Rohberichts. Die abschließende Prüfung mit `--with-audits` verlangt beide Berichte und Zusammenfassungen, gleicht Image-ID, Dateisystemschichten, Labels, Scanner und Prüfsummen ab und bewertet die Rohberichte erneut. Widersprüche und blockierende Funde verhindern das Manifest. Bei gesetztem Release-Tag sind die Scans zwingend. Vorläufige und abschließend geprüfte Manifeste sind anhand von `auditsVerified` unterscheidbar; letztere halten auch die Prüfsummen aller vier Scandateien fest. CI und Releaseanleitung verwenden die neue Abschlussprüfung.
- **Abnahme:** Passende aktuelle Artefakte bestehen; alte JARs, vertauschte oder veränderte Berichte, fehlende Nachweise und widersprüchliche Erfolgsmeldungen scheitern. Ein fehlgeschlagener Aufruf hinterlässt kein altes Erfolgsmanifest.
- **Geprüft:** Zwölf Node-Tests bestehen, einschließlich veralteter/fehlender JAR-Identität, falscher Image-ID, abweichender Schichten und Labels, geänderter Berichtsbytes, blockierender Rohbefunde trotz behauptetem Erfolg und unvollständiger Nachweise. Fehlende/ungültige POM oder Argumente lassen ebenfalls kein altes Manifest stehen. Praktisch wurden das R20-JAR wegen seiner alten Revision und die R20-Scans für die neuen Images abgelehnt. Neu-Paketierung mit Temurin 25.0.4.1+1 und Revision `2f24ffa` sowie beide Containerbuilds bestehen; Java-Tests wurden bei dieser Paketierung ausdrücklich übersprungen, der unveränderte Anwendungscode bleibt durch die 265 erfolgreichen Tests aus R19 abgedeckt. Produktionsstart und Neustart bestehen. Beide frischen OS-Scans bestehen: Anwendung **105 Pakete, acht MEDIUM/vier LOW**, Datenbank **149 Pakete, 13 MEDIUM/sieben LOW**, keine blockierenden Funde. Die Abschlussprüfung akzeptiert die aktuellen Nachweise; jede der vier einzeln entfernten Scandateien führt zum Abbruch und zur Entfernung des vorherigen Manifests. Wiederhergestellte Berichte ergeben erneut `auditsVerified: true`. Workflowprüfung mit actionlint 1.7.12 und `git diff --check` bestehen; entbehrliche Testcontainer und Volumes wurden entfernt. R21 bleibt bis zum nächsten Commit als veränderte Arbeitskopie markiert.
- **Grenzen:** Die Zuordnung ist keine signierte Attestierung, aktualisiert keinen älteren Scan desselben Images und ersetzt keine betriebliche Freigabe. Java-Anwendung, Dependencies und Containerpakete werden in R21 nicht geändert. Gehostete CI, Registry und Zielbetrieb bleiben offen.

### R22 – HTTPS und Proxy-Vertrauen durch die vollständige nginx-Strecke prüfen

- [x] Umgesetzt und lokal geprüft am 13. September 2026; R21 ist als `ff07fe4` committet
- **Befund:** Die vorhandenen Java-/HTTP-Tests prüfen direktes TLS sowie Tomcats Verarbeitung von Forwarded-Headern. Das dokumentierte nginx-Beispiel selbst und sein Zusammenspiel mit Produktions-Compose, Cookies, Redirects und IP-Quote waren bisher nicht automatisch geprüft.
- **Umsetzung:** `deploy/proxy-smoke-test.mjs` erstellt eine entbehrliche Installation und einen offiziellen nginx-Testcontainer mit festem Digest. Ein eigenes kurzlebiges Zertifikat wird vom Client samt Hostname geprüft. Nur die tatsächliche IP dieses Proxys wird vertraut. Aus dem nginx-Beispiel werden ausschließlich Zertifikatspfade und interne Upstream-Adresse angepasst. Der Test prüft HTTP-Weiterleitung, HSTS, Administratorlogin, Cookieattribute, CSRF/Logout, kanonische HTTPS-Redirects trotz gefälschter Header, unvertrauten Direktzugriff sowie die gemeinsame IP-Quote bei wechselnden behaupteten Client-Adressen. Er verwendet eine eigene reduzierte Testquote und hinterlässt einen Bericht mit Image-IDs und Konfigurationsprüfsumme. CI führt den Test aus und archiviert den Bericht; [proxy-testing.md](proxy-testing.md) beschreibt Aufruf und Grenzen.
- **Abnahme:** Die reale Proxy-Strecke erfüllt die dokumentierten Erwartungen; ein Login mit richtigem Passwort bleibt nach ausgeschöpfter Quellquote trotz geänderter Forwarded-Header gesperrt. Testprojekt, Volumes und Testschlüssel werden entfernt. Bestehende Dienste werden nicht verändert.
- **Geprüft:** Neu-Paketierung mit Temurin 25.0.4.1+1 und Revision `ff07fe4` sowie beide Imagebuilds einschließlich JAR-/Laufzeitzuordnung bestehen. Der vollständige nginx-Test besteht mit allen fünf Prüfgruppen. Beim ersten Lauf erkannte der Testhelfer das CSRF-Metafeld der Administratorseite noch nicht; nach Unterstützung von Formular- und Metafeldern besteht auch Logout. Erfolgsbericht unter `target/proxy-smoke.json`, Laufprotokoll unter `target/r22-proxy.log`; der Bericht enthält die tatsächlich gestarteten Image-IDs und die Beispielprüfsumme. JavaScript-Syntax, actionlint 1.7.12 und `git diff --check` bestehen. Beide entbehrlichen Testprojekte einschließlich Volumes und Testschlüsseln wurden entfernt. Die Paketierung übersprang Java-Tests ausdrücklich; für den unveränderten Anwendungscode bleiben die 265 erfolgreichen Tests aus R19 maßgeblich. OS-Scans und Wiederherstellung wurden in R22 nicht erneut ausgeführt; die aktuellen lokalen Images haben deshalb weiterhin ein vorläufiges Manifest mit `auditsVerified: false`. Vor Freigabe läuft die vollständige CI-Prüfkette. R22 ist noch nicht committet.
- **Grenzen:** Keine echte Domain, Zertifikatserneuerung, öffentliche Netz-/Firewallprüfung oder gehostete CI. Das gepinnte nginx-Image ist eine Testabhängigkeit und keine Auswahl oder Sicherheitsfreigabe des Betreiberproxys. Anwendungscode, POM und Produktionskonfiguration bleiben fachlich unverändert; die Betriebsabnahme des Zielhosts bleibt offen.

## 7. Ergänzter Funktionsumfang für 1.0

Festgelegt: interne und öffentliche Nutzung; anfangs eher kleine Installationen,
später auch größere Bestände. Seitenverschieben, Historie/Versionsvergleich und
Passwortänderung mit aktuellem Passwort gehören zum Pflichtumfang. Die bestehende
Historie und Wiederherstellung aus R15 bleiben erhalten. Details und Grenzen stehen
in [product-functions.md](product-functions.md).

### R23 – Passwortänderung im Profil

- [x] Umgesetzt und lokal geprüft am 13. September 2026; noch nicht committet
- **Umsetzung:** Eigenes Formular mit aktuellem Passwort, neuem Passwort und Wiederholung. Serverseitige Passwortregeln, CSRF, persistente Fehlversuchsbegrenzung und atomarer Hashwechsel verhindern unberechtigte oder konkurrierende Änderungen. Die Änderung betrifft ausschließlich das angemeldete Konto; Passwörter werden nicht in Fehlerformularen ausgegeben. Anschließend sind alle alten Sitzungen ungültig und eine neue Anmeldung ist nötig.
- **Abnahme:** Falsches aktuelles Passwort, abweichende Wiederholung, schwaches neues Passwort, ausgeschöpfte Quote und fehlendes CSRF ändern das Konto nicht. Ein erfolgreicher Wechsel beendet beide zuvor geöffneten Sitzungen; das neue Passwort funktioniert im Browser und der Benutzer kann keine fremde Konto-ID unterschieben.
- **Zusätzlicher Bedienungsbefund:** Die bisherige Seitenleiste drückte bei 390 Pixeln Breite das Profilformular aus dem Bild. Das mobile Layout verwendet jetzt eine einblendbare Seitenleiste, eine angepasste Kopfleiste und umbrechende Formular-/Aktionszeilen. Browserprüfungen kontrollieren sichtbare Formularbreite, Toggle-/Escape-Bedienung und leere Passwortfelder nach Fehlern.

### R24 – Seiten samt Unterseiten verschieben

- [x] Umgesetzt und lokal geprüft am 13. September 2026; noch nicht committet
- **Umsetzung:** Administrativer Dialog mit paginierter Zielauswahl und Suche; Rechteänderungen bleiben damit in der bisherigen Administratorzuständigkeit. Vererbung folgt dem neuen Elternteil; lokale Rechte bleiben bestehen. Beim Umzug auf die oberste Ebene werden bisher wirksame vererbte Rechte als lokale Freigaben gespeichert. Ein Snapshot hält den vorherigen Seitenstand fest, Revisionen invalidieren offene Formulare im Unterbaum. Migration `1.0.12-page-moves` ergänzt eine transaktionale Sperre ausschließlich für Strukturverschiebungen.
- **Abnahme:** Rechte und Unterseiten folgen dem vereinbarten Verhalten; lokale Freigaben und Seiten-IDs bleiben erhalten. Selbst-/Unterbaumziele, gelöschte Ziele, fehlende/veraltete Revisionen, unberechtigte Benutzer und fehlendes CSRF werden abgelehnt. Zwei gegenläufige parallele Verschiebungen können keinen Kreis erzeugen.

### R25 – Gespeicherte Versionen vergleichen

- [x] Umgesetzt und lokal geprüft am 13. September 2026; noch nicht committet
- **Umsetzung:** Vergleich mit der aktuellen Seite oder einem zweiten gespeicherten Stand; Auswahl bleibt beim Blättern erhalten. Bereinigte Fassungen stehen nebeneinander, Text-/Namensänderungen werden markiert, HTML-Unterschiede sind aufklappbar. Labels ohne historischen Snapshot bleiben als unbekannt gekennzeichnet. Große Vergleiche verwenden vollständige Blöcke statt unbeschränktem quadratischem Aufwand.
- **Abnahme:** Vergleich ist nur mit heutigen Bearbeitungsrechten möglich und prüft beide Snapshot-Zugehörigkeiten. Fremde Versionen und unberechtigte Leser werden abgelehnt; historisches HTML kann keinen Code ausführen. Browserprüfung umfasst Vergleichsansicht und tatsächliche Bedienung.

**Gemeinsamer Prüfnachweis R23–R25:** Der vollständige Maven-Lauf besteht mit
275 Surefire-Tests und einem Test des paketierten JARs einschließlich Chromium
(`target/r23-verify.log`), ohne Fehler oder übersprungene Tests. Nach den letzten
Korrekturen bestehen erneut 44 ausgewählte Tests für Produktfunktionen,
Versionsvergleich, Passwortspeicherung und Sitzungen sowie der JAR-/Browsertest
(`target/r23-acceptance.log`). Dieser letzte Lauf prüft auch die getrennten
Quotenbereiche für Login und Passwortänderung. Die Browserprüfung bedient die
neuen Funktionen tatsächlich und prüft das Profil bei 390 Pixeln Breite;
Screenshots liegen unter `target/product-profile-mobile.png` und
`target/product-version-compare.png`.

Die abschließend paketierte Anwendung und das Datenbank-Image bestehen den
Containerbuild samt JAR-/Laufzeitzuordnung (`target/r23-accepted-build.log`).
Der vollständige HTTPS-/nginx-Test besteht mit diesen Images in allen fünf
Prüfgruppen (`target/r23-accepted-proxy.log`, `target/proxy-smoke.json`).
Das entbehrliche Proxy-Testprojekt einschließlich Volumes und Schlüsseln wurde
entfernt; vorhandene Entwicklungsdienste wurden nicht verändert.

Backup, Upgrade mit der neuen Migration und Rollback bestehen mit dem
R13-Ausgangsimage und den neuen Funktionsimages (`target/r23-recovery.log`);
Konten, Rechte und Dateiinhalte bleiben erhalten. Dieser Wiederherstellungslauf
erfolgte vor den abschließenden Änderungen an Vergleichs-Lesetransaktion und
Passwortquoten; Schema und Verschiebungslogik wurden danach nicht verändert.
OS-Paketscans wurden nicht erneut ausgeführt; POM, npm-Abhängigkeiten und
Containerpakete bleiben unverändert. Das lokale Manifest bleibt vorläufig mit
`auditsVerified: false`. Die vollständige CI und die betriebliche Freigabe des
späteren sauberen Release-Commits stehen weiterhin aus.

**Noch optionale Produktentscheidung:** Passwortvergessen per E-Mail ist vorerst
zurückgestellt; die Rückfrage zum Umfang ist noch offen. Administratoren können
bereits neue Passwörter vergeben. Selbstbedienung per E-Mail braucht eine separate
Umsetzung mit verifizierten Adressen, Mailkonfiguration und Einmal-Tokens.
Für das Verschieben ist vorläufig die empfohlene Administratorregel umgesetzt;
eine gewünschte Erweiterung auf Bearbeiter ist gesondert zu entscheiden.

## 8. Gemeinsame Release-Prüfung nach den Funktionsergänzungen

### R26 – Committeten Funktionsstand vollständig lokal prüfen

- [x] Lokal abgeschlossen am 13. September 2026; Dokumentation noch nicht committet
- **Ausgangslage:** R23–R25 sind als `155e7101cdfa48b60ae236e0eb2eb9b5462ccda6` committet. Die letzten Nachweise stammten noch aus der veränderten Arbeitskopie, teilweise aus unterschiedlichen Zwischenständen; die OS-Scans waren nicht erneuert.
- **Umfang:** Vollständiger Maven-Lauf, neue Container aus dessen JAR, Produktionsstart/Neustart, HTTPS-Proxy, Backup/Upgrade/Rollback, frisch aufgelöster Dependency-Baum samt OSV-Prüfung, beide OS-Scans und abschließende Artefaktzuordnung. Das Betriebsprotokoll ergänzt konkrete Prüfungen für Passwortwechsel, Verschieben, Vergleich und mobile Bedienung.
- **Geprüft:** `target/r26-verify.log`: **277 Tests erfolgreich**, keine Fehler oder übersprungenen Tests (276 Surefire plus ein JAR-/Chromium-Test). Zwölf Node-Tests für Scanbewertung und Artefaktzuordnung bestehen. OSV prüft **277 Maven-/npm-Paketversionen ohne Befund**. Neue Images `knowledgeroot:r26-local` und `knowledgeroot:r26-database-local` bestehen Build, Produktionsstart einschließlich Neustart und sämtliche fünf HTTPS-/nginx-Prüfgruppen. Beide frischen OS-Scans bestehen: Anwendung **105 Pakete, acht MEDIUM/vier LOW**, Datenbank **149 Pakete, 13 MEDIUM/sieben LOW**, jeweils keine blockierenden Funde. Das abschließende Manifest bestätigt die JAR-/Image-/Scan-Zuordnung und `auditsVerified: true`.
- **Wiederherstellung:** Backup, Upgrade vom gepinnten R13-Ausgangsstand mit MariaDB 12.2.2 auf das neue Image mit MariaDB 12.3.3 und Snapshot-Rollback auf den Ausgangsstand bestehen (`target/r26-recovery.log`). Login, öffentliche/private Seiten, Gruppenzugriff und Dateibytes sind nachgewiesen. Entbehrliche Testprojekte einschließlich Volumes wurden entfernt; die vorhandenen Entwicklungsdienste blieben unverändert. `git diff --check` besteht.
- **Nachweise:** `target/r26-verify.log`, `target/r26-evidence-tests.log`, `target/r26-build.log`, `target/r26-smoke.log`, `target/r26-proxy.log`, `target/r26-dependency-tree.log`, `target/r26-dependency-audit.log`, `target/r26-app-audit.log`, `target/r26-db-audit.log`, `target/r26-manifest.log` sowie die zugehörigen JSON-Berichte unter `target/`. Das Manifest wurde vor den anschließenden Dokumentationsänderungen bei unveränderten versionierten Dateien erstellt (`dirty: false`); es beschreibt den genannten Funktionscommit, nicht einen späteren Dokumentationscommit.
- **Grenzen:** Lokale Windows-/Linux-amd64-Prüfung, keine gehostete CI oder Produktionsfreigabe. Die unveränderten Restbefunde bleiben gemäß den getrennten App-/Datenbankbewertungen betrieblich zu entscheiden. Echte Domain, Last-/Alarmierungsgrenzen, Betreiber, RPO/RTO und dauerhafte Archivierung bleiben offen. Kein Tag und keine Veröffentlichung; die anschließenden Dokumentationsänderungen sind noch nicht committet.

### R27 – Wiederholbare Lastszenarien für Suche und Navigation

- [x] Implementiert und lokal geprüft am 13. September 2026; committet als `03735d5`
- **Ausgangslage:** Es fehlte ein wiederholbarer HTTP-Lastvergleich. Die Einzelmessung aus R10 war keine Prüfung gleichzeitiger Requests. Die geplante Nutzung reicht von kleinen internen Installationen bis zu größeren öffentlichen Beständen.
- **Umsetzung:** `deploy/load-smoke-test.mjs` erzeugt eine entbehrliche Compose-Installation mit synthetischen Seiten, Gast-/Gruppenrechten und vererbenden Unterseiten. Acht Leseabläufe werden mit begrenzter Parallelität nach einem Aufwärmlauf gemessen. Status und Inhalte müssen stimmen; private Gastinhalte zählen als Fehler. Bericht mit Fehlerquote, p50/p95/p99 je Szenario, Durchsatz, Ressourcenmomentaufnahmen sowie Image-/Skriptzuordnung. Seitenzahl, Zweigbreite, Requestzahl, Parallelität und optionales p95-Budget sind begrenzt konfigurierbar. CI ergänzt einen kleinen Lauf und archiviert dessen Bericht auch bei Fehlern.
- **Abnahme:** 1000 und 10000 Seiten jeweils mit einem und acht Workern ohne falsche Antworten oder Datenfreigaben messen. Der Messhelfer prüft Parallelitätsbegrenzung und verzögerte Antwortkörper mit echtem HTTP; falsche Inhalte, Verbindungsfehler und unzulässige Parameter dürfen keinen Erfolg ergeben. Nach jedem Lauf sind ausschließlich die neu erstellten Testressourcen entfernt.
- **Gemessen:** Beide Bestände mit je 160 Requests pro Parallelitätsstufe bestehen, insgesamt **640 gemessene Requests ohne Fehler**, zusätzlich Aufwärmrequests. Bei 1000 Seiten: p95 **70,46 ms** mit einem Worker und **117,06 ms** mit acht; bei 10000 Seiten: **649,00 ms** beziehungsweise **582,54 ms**. Das sind Gesamtwerte des festgelegten Szenariomixes; einzelne Such-/Navigationswerte stehen separat in `target/r27-load-1000.json` und `target/r27-load-10000.json`. Die getesteten R26-Images enthalten den unveränderten Funktionscommit `155e710`; das neue Testskript stammt aus der Arbeitskopie nach `c8db67d`. Beide Testprojekte und Volumes sind entfernt. Vier Node-Tests des Messhelfers sowie JavaScript-Syntax, actionlint und `git diff --check` bestehen.
- **Grenzen:** Kurzer synthetischer Lesevergleich ohne Produktionsgrenzwerte, keine Kapazitätszusage. Eigene Daten, lange Hierarchien, Schreib-/Upload-/Loginlast, Dauerlast, TLS, Metrikverläufe und externe Alarmierung bleiben in der Betriebsabnahme. Details und Aufrufe stehen in [load-testing.md](load-testing.md). Der Anwendungscode und seine Abhängigkeiten werden in R27 nicht verändert.

### R28 – Breite Seitenhierarchien in der Navigation begrenzen

- [x] Implementiert und lokal geprüft am 13. September 2026; committet als `85efac8`
- **Befund:** Bei 10000 Seiten und acht Workern erreicht die Gast-Seitenleiste im kurzen lokalen Lauf p95 **797,09 ms**; die beiden erfolgreichen Gast-Suchszenarien liegen bei **78,97/82,42 ms**. `SidebarController` lädt derzeit alle unmittelbaren Unterseiten und prüft jede Freigabe separat. Die SQL-basierte Sichtbarkeitsfilterung und Pagination aus R10 erfassen diese Navigation noch nicht. Gemessen wurde auf einer Docker-Engine mit sechs CPUs und rund 16 GiB RAM, ohne daraus eine Produktionskapazität abzuleiten.
- **Umsetzung:** Eigene Navigationsprojektion mit ID, Name, Revision und lesbarem Elternverweis; keine Inhalte oder Anhänge laden. Die bestehende SQL-Sichtbarkeitsregel greift vor `LIMIT 51`. Die Oberfläche zeigt bis zu 50 Einträge und lädt über die letzte sichtbare ID weiter. Nachladen ersetzt nur den Fortsetzungsbutton, Zuklappen nur den jeweiligen Knoten. Die gespeicherte Browsernavigation merkt Aufklapp- und Nachladeoperationen in Reihenfolge und stellt sie mit aktuellen Rechteprüfungen wieder her. Der lokale Filter ist als Filter der geladenen Seiten gekennzeichnet.
- **Zusätzlicher Browserbefund:** Gemerkte Seiten erscheinen im Baum und im Starred-Reiter. Die bisherige Aktiv-Markierung erfasste nur den ersten Link und konnte damit im ausgeblendeten Reiter landen. Sie markiert jetzt alle passenden Navigationseinträge; der Browserfall prüft eine nachgeladene, gemerkte Seite auch nach einem vollständigen Neuladen.
- **Abnahme:** Breite Ebenen vollständig über weitere Abschnitte erreichbar, unverändert korrekte Gast-/Gruppenrechte und Navigation. Den bestehenden R27-Lauf vor/nach der Änderung vergleichen; die Zahl geladener Einträge pro Request ist begrenzt. Zeitwerte getrennt von geteiltem Rechner, Warmup und Datenbestand bewerten.
- **Tests:** Der vollständige serverseitige Lauf besteht mit **280 Surefire-Tests** (`target/r28-verify.log`); sein anschließender Browserlauf deckte die oben korrigierte Starred-Wechselwirkung auf. Nach den Browserkorrekturen bestehen erneut sechs gezielte Controller-/MariaDB-Tests und der vollständige JAR-/Chromium-Test (`target/r28-acceptance.log`, **BUILD SUCCESS**). Geprüft sind breite Root- und Unterseitenebenen, fortbestehende aufgeklappte Nachbarn, Sterne, Aktiv-Markierung, Wiederherstellung nach vollständigem Neuladen, private/gelöschte Seiten, Gruppenentzug und ungültige Parameter. Screenshot unter `target/sidebar-pagination.png`. Containerbuild samt JAR-/Laufzeitzuordnung und `git diff --check` bestehen.
- **Lastvergleich:** Mit unverändertem R27-Szenario sind **640 gemessene Requests ohne Fehler** erfolgreich. Bei 1000 Seiten liegt das Gesamt-p95 mit einem/acht Workern jetzt bei **37,74/80,69 ms** (vorher **70,46/117,06 ms**); bei 10000 Seiten bei **82,71/133,52 ms** (vorher **649,00/582,54 ms**). Die Gast-Seitenleiste bei 10000 Seiten und acht Workern liegt bei **134,44 ms** statt **797,09 ms**. Maßgeblich sind `target/r28-load-1000.json` und `target/r28-load-10000.json` sowie die aufbewahrten R27-Berichte. Die Abfrage liefert jetzt einen Abschnitt statt der ganzen Ebene; sämtliche weiteren Einträge bleiben über Nachladen erreichbar. Beide neuen Testprojekte und Volumes wurden entfernt.
- **Grenzen:** Kurze lokale Messungen mit jeweils 20 Werten pro Szenario/Stufe auf geteilter Hardware, kein Produktionsgrenzwert und keine Kapazitätszusage. Aufbewahrung der Navigation nutzt optionalen Browser-Sitzungsspeicher; bei geänderten Freigaben kann die wiederhergestellte Ansicht abweichen. Dependency-/OS-Scans und Restore wurden in R28 nicht erneut ausgeführt; POM, Containerpakete und Datenbankschema bleiben unverändert. Die neuen Images enthalten die Arbeitskopie nach `03735d5` und haben ein vorläufiges Manifest (`dirty: true`, `auditsVerified: false`). Gehostete CI und Zielbetrieb bleiben abzunehmen.

### R29 – Aktuellen Stand in der gehosteten CI prüfen

- [x] Erledigt am 16. September 2026; Testkorrektur committet als `9329b03`
- **Befund:** Der erste aktuelle Linux-Lauf besteht die 280 serverseitigen Tests, scheitert aber in `ApplicationSmokeIT` beim Wechsel auf die mobile Ansicht. Die CSS-Breite ist bereits angepasst, während das asynchrone `matchMedia`-Ereignis den ARIA-Zustand der Seitenleiste noch nicht aktualisiert hat. Ein unmittelbares JUnit-Auslesen ist hier nicht mit dem Browserereignis synchronisiert.
- **Korrektur:** Playwright prüft den erwarteten `aria-expanded`-Wert mit automatischen Wiederholungen und begrenzter Wartezeit nach Größenwechsel, Öffnen und Escape. Alle drei Zustände bleiben verbindlich; keine feste Schlafpause und keine abgeschwächte Assertion.
- **Lokal geprüft:** Sechs gezielte Controller-/MariaDB-Tests und der vollständige JAR-/Chromium-Test bestehen mit Temurin 25.0.4.1+1 (`target/r29-acceptance.log`, **BUILD SUCCESS**). `git diff --check` besteht.
- **Abnahme:** Lokaler JAR-/Chromium-Test und anschließend vollständiger GitHub-Lauf einschließlich Container, Proxy, Lastmessung, aktueller Scans und Wiederherstellung. Ein grüner CI-Lauf ersetzt nicht die Abnahme im Zielbetrieb.
- **Gehostet geprüft:** [GitHub-Lauf 35148713003](https://github.com/lordlamer/jknowledgeroot/actions/runs/35148713003) für `9329b0396c706f6fce65e6d514b574eecd4f8886`: **Verify erfolgreich**, Publish übersprungen. 280 Surefire-Tests und ein vollständiger JAR-/Chromium-Test ohne Fehler oder übersprungene Tests. Containerstart einschließlich Neustart, HTTPS-/Header-Isolation, Backup, Upgrade und Snapshot-Rollback bestehen. Der synthetische Lauf mit 1000 Seiten liefert bei einem/vier Workern je 80 Requests ohne Fehler, Gesamt-p95 **50,76/97,51 ms**. Das sind Runner-Messwerte ohne Produktionskapazitätszusage.
- **Aktuelle Sicherheitsnachweise:** OSV prüft **277 Paketversionen ohne Paket-/Advisory-Treffer**. OS-Scans erfassen 105 App- und 149 Datenbankpakete, jeweils **null blockierende Befunde**; dies bedeutet nicht, dass alle niedrigeren Befunde verschwunden sind. Die abschließende Artefakt-/Scan-Zuordnung mit `--with-audits` besteht für denselben Commit. OS-, Proxy- und Lastberichte sind als CI-Artefakt `container-os-audit` mit 14 Tagen Aufbewahrung hinterlegt. Vollständiges Jobprotokoll zusätzlich lokal unter `target/r29-ci-fixed-job.log`. Kein Release-Tag und keine Veröffentlichung.
- **Zusätzliche Klärung:** GitHub meldet 78 offene Dependabot-Befunde, darunter 14 kritische und 23 hohe. Die REST-Abfrage ordnet alle dem Manifestpfad `home/runner/work/jknowledgeroot/jknowledgeroot/pom.xml` zu. Der am 16. September gelesene GitHub-SBOM enthält tatsächlich noch Spring Boot 3.5.11, Tomcat 10.1.52, Thymeleaf 3.1.3 und SnakeYAML 1.23. Der aktuelle Build verwendet bereits andere Versionen, etwa Spring Boot 4.1.1 und Tomcat 11.0.25. Aktuelle Scans und die Aktualisierung des GitHub-Abhängigkeitsgraphen müssen getrennt geprüft werden; Meldungen werden nicht pauschal geschlossen. Lokale REST-Nachweise: `target/r29-dependabot-open.json` und `target/r29-github-sbom.json`.

### R30 – GitHubs Abhängigkeitsgraphen wieder aktuell halten

- [x] Erledigt am 19. September 2026; Implementierung committet als `f8388a6`, gehostet geprüft mit `12299dd`
- **Befund:** Die frühere CI übermittelte Maven-Abhängigkeiten mit `advanced-security/maven-dependency-submission-action` (beispielsweise in Commit `a5a746f`). Im aktuellen Verify-Workflow fehlt diese Übermittlung. GitHubs SBOM nennt weiterhin `maven-dependency-tree-action` als Quelle und führt alte aufgelöste Versionen neben dem aktuellen statisch gelesenen Manifest. Dadurch bleiben Dependabot-Warnungen für bereits ersetzte Versionen sichtbar.
- **Umsetzung:** Aufgelöste Abhängigkeiten des geprüften Hauptbranches wieder regelmäßig an GitHub übermitteln. Schreibrechte auf diesen Zweck begrenzen; fremde Pull Requests erhalten keine erhöhten Rechte. Die bisherige Snapshot-Quelle berücksichtigen, damit alte Daten nicht zusätzlich bestehen bleiben. OSV- und Containerprüfungen bleiben eigenständige Release-Prüfungen.
- **Technischer Rahmen:** Laut [GitHub-API-Dokumentation](https://docs.github.com/en/rest/dependency-graph/dependency-submission) bestimmt die Kombination aus `job.correlator` und `detector.name`, welcher Snapshot eine frühere Übermittlung ersetzt. Die bisherigen Werte vor der Umstellung ermitteln; ein neuer Workflowname allein beseitigt die alte Quelle nicht. Die API verlangt `contents: write`; diese Berechtigung gehört ausschließlich in den dafür vorgesehenen vertrauenswürdigen Job.
- **Abnahme:** Nach einem erfolgreichen Lauf GitHubs SBOM mit dem tatsächlichen Dependency-Baum vergleichen. Alte Boot-/Tomcat-/SnakeYAML-Versionen dürfen nicht als aktuelle Abhängigkeiten erscheinen. Verbleibende Warnungen einzeln gegen den aktuellen Stand prüfen; keine pauschale manuelle Unterdrückung.
- **Implementiert:** Der Verify-Job erzeugt aus seinem aufgelösten Maven-Baum einen Snapshot und archiviert Baum, Snapshot und OSV-Bericht. Ein separater Job mit `contents: write` läuft ausschließlich nach erfolgreichem Verify auf einem Push nach `master`; Pull Requests und Tags übermitteln nichts. Er übernimmt das Artefakt desselben Laufs, prüft Commit und Run-ID sowie den aktuellen Hauptbranch und sendet erst danach an GitHub. Übermittlungen werden serialisiert; bereits überholte Builds werden übersprungen. Der Token steht nur im Übermittlungsschritt bereit. Der normale Verify-Job behält ausschließlich Leserechte.
- **Alte Quelle ersetzen:** Die ursprüngliche Action `571e99aab1055c2e71a1e2309b9691de18d6b7d6` verwendete nach Prüfung ihres ausgelieferten Codes `detector.name=maven-dependency-tree-action` und den Jobnamen `build` als Correlator. Der neue Adapter behält diese Identität ausdrücklich bei und verwendet den korrekten relativen Manifestpfad `pom.xml`. Er führt weder den alten Maven-Plugin-Code aus noch unterdrückt er einzelne Warnungen. Frontend-Abhängigkeiten bleiben im vorhandenen npm-Lockfile und im gemeinsamen OSV-Scan erfasst.
- **Lokal geprüft:** Sechs Node-Tests prüfen Graphkanten, Mehrfachvorkommen, direkte/transitive Beziehungen, Test-/Laufzeitabhängigkeiten, Klassifikatoren, unvollständige Eingaben, fremde/veraltete Builds und API-Fehler. actionlint und `git diff --check` bestehen. Ein frisch aufgelöster Maven-Baum wird zusätzlich durch den echten CLI-Aufruf verarbeitet; Nachweise unter `target/r30-dependency-tree.json` und `target/r30-dependency-snapshot.json`. Abhängigkeiten und Anwendungscode bleiben unverändert.
- **Erster gehosteter Lauf:** [35436141585](https://github.com/lordlamer/jknowledgeroot/actions/runs/35436141585) für `f8388a6` besteht Anwendungstests, Browser, Container, Proxy, Last, OS-Scans und Wiederherstellung. Der aktuelle OSV-Scan findet jedoch zwei am 18. September aktualisierte Bouncy-Castle-Advisories und stoppt korrekt vor der Übermittlung. Das notwendige Dependency-Update ist separat in R31 beschrieben; der Graph ist zu diesem Zeitpunkt noch nicht aktualisiert.
- **Gehostete Abnahme:** Nach R31 besteht [GitHub-Lauf 35436954016](https://github.com/lordlamer/jknowledgeroot/actions/runs/35436954016) für `12299dd0b7f32a8d14eee9cf220bc39fa425454e` vollständig: `verify` und `dependency-graph` erfolgreich, Veröffentlichung übersprungen. GitHub akzeptiert Snapshot **101652536**. Der anschließende SBOM-Vergleich findet **alle 199 erwarteten Maven-Koordinaten, keine fehlende und keine zusätzliche versionierte Maven-Koordinate**. Die alten Boot-/Tomcat-/SnakeYAML-Versionen sind ersetzt; Bouncy Castle steht auf 1.86. Die offenen Dependabot-Warnungen gehen von **81 auf 0** zurück, ohne manuelles Schließen oder Unterdrücken. Nachweise: `target/r30-ci-dependency-graph.log`, `target/r30-sbom-after.json`, `target/r30-alerts-after.json` und `target/r30-graph-comparison.json`; CI-Artefakt `verified-dependencies` mit 14 Tagen Aufbewahrung.

### R31 – Neu erkannte Bouncy-Castle-Befunde beheben

- [x] Erledigt am 19. September 2026; committet als `12299dd`
- **Befund:** MinIO 9.0.3 bringt `org.bouncycastle:bcprov-jdk18on:1.84` transitiv mit. Der aktuelle Scan meldet [CVE-2026-8763 / GHSA-9pwp-9qqc-pr26](https://github.com/advisories/GHSA-9pwp-9qqc-pr26) (Zertifikats-Namensbeschränkungen, kritisch) und [CVE-2026-13506 / GHSA-qp49-qgx5-5m26](https://github.com/advisories/GHSA-qp49-qgx5-5m26) (ASN.1-Rekursion, hoch). Beide Advisory-Einträge wurden am 18. September aktualisiert und betreffen Versionen vor 1.85. Die tatsächliche Erreichbarkeit dieser speziellen Funktionen wurde nicht nachgewiesen; die betroffene Bibliotheksversion wird trotzdem ersetzt.
- **Umsetzung:** Gezielter `dependencyManagement`-Override für `bcprov-jdk18on` auf **1.86**, das [stabile Herstellerrelease vom 15. September](https://www.bouncycastle.org/resources/new-release-bouncy-castle-java-1-86/) mit weiteren Sicherheitskorrekturen; Veröffentlichung auf Maven Central geprüft. Die Ausnahme ist mit ihrer Ursache in der POM kommentiert und kann entfallen, sobald MinIO mindestens diesen Stand mitbringt. Keine Änderung an eigenen Kryptografie- oder Speicherfunktionen.
- **Abnahme:** Aufgelösten Baum und frischen OSV-Scan prüfen, bestehende Speicher- und JAR-/MinIO-/Browserprüfungen bestehen lassen, danach vollständige gehostete CI und R30-Graphvergleich wiederholen.
- **Lokal geprüft:** 13 Speichertests und der vollständige JAR-/MinIO-/Chromium-Test bestehen (`target/r31-acceptance.log`, **BUILD SUCCESS**). Das ausführbare JAR enthält `bcprov-jdk18on-1.86.jar`. Der neu aufgelöste Baum bestätigt die Version; der frische OSV-Scan meldet bei **277 Paketversionen null Treffer** (`target/r31-dependency-audit.json`). Der R30-Adapter verarbeitet auch diesen Baum erfolgreich mit 199 Maven-Paketen.
- **Gehostet geprüft:** Derselbe erfolgreiche Lauf wie R30: **280 Surefire-Tests, ein JAR-/Chromium-Test und sechs Snapshot-Tests** bestehen. Containerstart/Neustart, HTTPS-/Header-Isolation sowie Backup/Upgrade/Snapshot-Rollback sind erfolgreich. Der 1000-Seiten-Lastlauf liefert bei einem/vier Workern je 80 Requests ohne Fehler (Gesamt-p95 **61,98/92,67 ms**, keine Produktionskapazitätszusage). OSV bestätigt erneut **277 Paketversionen ohne Treffer**; OS-Scans erfassen 105 App- und 149 Datenbankpakete, jeweils ohne blockierende Befunde. Die abschließende Artefakt-/Scan-Zuordnung mit `--with-audits` besteht. Protokoll: `target/r30-ci-verify.log`. Niedrigere OS-Befunde und die Abnahme im Zielbetrieb bleiben offen; kein Release-Tag und keine Veröffentlichung.

### R32 – Historie schützen und Release-Freigaben technisch vorprüfen

- [x] Grundschutz und technische Vorprüfung erledigt am 19. September 2026;
  committet als `087eae0`. Persönliche Freigaberegeln bleiben offen.
- **Befund:** `master` war ungeschützt, Rulesets fehlten. Es existiert die Umgebung `knowledgeroot`, aber keine Umgebung `release`. Laut [GitHub-Dokumentation](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments) kann ein Workflow eine fehlende Umgebung automatisch ohne Schutzregeln anlegen. `environment: release` allein garantiert deshalb keine menschliche Freigabe.
- **Aktivierter Grundschutz:** Ruleset **23697742** verhindert Force-Pushes und Löschen von `master`; Ruleset **23697743** verhindert Ändern und Löschen bestehender `v*`-Tags. Beide sind aktiv, ohne Bypass-Akteure, und wurden nach Anlage per API gegen die versionierten JSON-Konfigurationen unter `.github/rulesets/` geprüft. Normale Pushes, neue Tags und andere Branches bleiben möglich. Es wurden keine Branches, Tags oder Inhalte entfernt und keine Registry-Secrets gelesen. Nachweise: `target/r32-repository-before.json` und `target/r32-active-rulesets.json`.
- **Release-Vorprüfung:** Der Verify-Job liest bei Tags vor dem Build die Umgebung `release` und ihre Ref-Regeln; der Publish-Job prüft sie erneut vor dem Registry-Login. Mindestens ein konfigurierter Reviewer und ausschließlich die Tag-Regel `v*` sind erforderlich. Fehlende Umgebung, fehlende Reviewer, zusätzliche Branch-Regeln, unvollständige Antworten und API-Fehler führen zum Abbruch. Die Prüfung nutzt nur zusätzliche Leserechte (`actions: read`), verändert keine GitHub-Einstellungen und ist für Einzel- und Fremdfreigabe geeignet.
- **Lokal geprüft:** Fünf Node-Tests decken beide Freigabemodelle, ungeschützte/fehlerhafte Umgebungen, zusätzliche Ref-Regeln, unvollständige Pagination, HTTP-Fehler, Redirect-Schutz und ungültige Repository-Pfade ab. actionlint und `git diff --check` bestehen. Der echte lesende Aufruf gegen GitHub bricht wegen der noch fehlenden Umgebung erwartungsgemäß mit HTTP 404 ab (`target/r32-release-check-negative.log`); kein Tag wurde angelegt und keine Veröffentlichung ausgelöst.
- **Gehostet geprüft:** [GitHub-Lauf
  35439935570](https://github.com/lordlamer/jknowledgeroot/actions/runs/35439935570)
  für `087eae02e02c456848262d46c17c5039ad9ae072` besteht vollständig: `verify`
  und `dependency-graph` erfolgreich, `publish` übersprungen. Fünf neue
  Schutztests, 280 Surefire-Tests und der JAR-/Chromium-Test bestehen.
  Container-/Proxy-/Last- und Restore-/Upgrade-/Rollbackprüfungen sind
  erfolgreich; OSV prüft 277 Paketversionen ohne Treffer, beide OS-Scans haben
  keine blockierenden Befunde. Die Artefakt-/Scan-Zuordnung besteht und GitHub
  akzeptiert Snapshot 101656459. Protokolle: `target/r32-ci-verify.log` und
  `target/r32-ci-dependency-graph.log`. Die Release-Tag-Schritte wurden in
  diesem Master-Lauf nicht ausgeführt; ein realer positiver Freigabeablauf
  bleibt nach Einrichtung der Umgebung abzunehmen.
- **Offene Einrichtung:** Review-Modell und gegebenenfalls weitere GitHub-Person klären; anschließend verpflichtenden `verify`-Check mit PR-Regeln und die Umgebung `release` konfigurieren. `dependency-graph` und `publish` sind keine erforderlichen PR-Checks, da sie dort nicht laufen. Administrator-Bypass der Umgebung, richtige Secret-Ablage und echte Freigabe bleiben zusätzlich abzunehmen. Konkrete Konfiguration und Grenzen stehen in [repository-protection.md](repository-protection.md). Der historische Kontext `knowledgeroot` wurde nicht verändert.

### R33 – Freigaberegeln für einen alleinigen Entwickler aktivieren

- [x] GitHub-Konfiguration am 19. September 2026 aktiviert und per API geprüft.
  Secret-Umstellung und tatsächliche Veröffentlichung bleiben separate offene
  Abnahmen.
- **Entscheidung:** Der Eigentümer arbeitet allein. Keine verpflichtende
  Zustimmung durch eine zweite Person; erfolgreiche CI vor dem Merge und
  ausdrückliche eigene Bestätigung einer Veröffentlichung bleiben erforderlich.
- **Hauptbranch:** Zusätzliches Ruleset **23698955** verlangt einen Pull
  Request, erledigte Review-Kommentare und `verify` von GitHub Actions (App-ID
  `15368`) mit aktuellem Basisbranch. Null erforderliche Review-Freigaben, keine
  Code-Owner-/Letzter-Push-/Zusatzfreigabe und keine Bypass-Akteure. Direkte
  Pushes nach `master` sind damit gesperrt. Die bisherigen Historien-/Tag-Regeln
  bleiben aktiv; `dependency-graph` und `publish` sind keine erforderlichen
  PR-Checks.
- **Veröffentlichung:** Umgebung `release` mit `lordlamer` (ID `1414066`) als
  einzigem Reviewer, `prevent_self_review: false`, `can_admins_bypass: false`
  und genau einer Ref-Regel vom Typ Tag mit Muster `v*`. Konfigurationen unter
  `.github/rulesets/master-verification.json` und `.github/environments/`. Der
  normale Ablauf ist Arbeitsbranch → Pull Request → erfolgreiches Verify →
  eigener Merge; später Release-Tag → Verify → eigene Bestätigung des
  Publish-Jobs.
- **Geprüft:** Konfiguration zurückgelesen und mit den JSON-Vorgaben verglichen;
  wirksame `master`-Regeln kontrolliert. Der echte lesende Release-Check besteht
  mit der neuen Umgebung; fünf bestehende Schutztests und `git diff --check`
  bestehen. Nachweise: `target/r33-repository-before.json`,
  `target/r33-repository-after.json`, `target/r33-release-check.log` und
  `target/r33-secret-locations.json`. Anwendung, Abhängigkeiten und Workflow
  wurden nicht verändert; kein erneuter vollständiger Build.
- **Offen:** Die beiden Docker-Hub-Secrets sind auf Repository-Ebene vorhanden,
  `release` enthält noch keine Secrets. Vorhandene Werte sind nicht auslesbar;
  der Eigentümer muss sie direkt in GitHub als Environment-Secrets hinterlegen.
  Erst anschließend die Repository-Kopien entfernen und die Ablage erneut
  prüfen. Kein Secret-Wert gelesen oder geändert. Ein tatsächlicher PR-Merge
  unter den neuen Regeln, eine Release-Bestätigung und der Publish-Ablauf sind
  noch nicht praktisch nachgewiesen. Kein Tag, keine Veröffentlichung und keine
  Produktionsfreigabe.

### R34 – Den verpflichtenden Pull-Request-Ablauf praktisch prüfen

- [x] Erledigt am 19. September 2026; R33-Commit `7c203e6` und ergänzende
  Markdown-Korrekturen über
  [PR #262](https://github.com/lordlamer/jknowledgeroot/pull/262) als `6722957`
  zusammengeführt. Hauptbranch-CI erfolgreich.
- **Umfang:** Die committeten Konfigurationen und Nachweise über einen
  Arbeitsbranch mit vollständiger gehosteter CI nach `master` übernehmen. Ohne
  zusätzliche Person mergen können, während die PR-/CI-Regeln aktiv bleiben.
  Keine Umgehung oder vorübergehende Abschaltung der Schutzregeln.
- **Abnahme:** `verify` muss für den aktuellen PR-Stand erfolgreich sein.
  `dependency-graph` und `publish` bleiben im PR übersprungen. Anschließend
  regulärer Merge ohne fremde Review-Freigabe; dessen Hauptbranch-Lauf muss
  ebenfalls bestehen und den Dependency-Snapshot aktualisieren. Die getrennte
  Release-Bestätigung wird dabei nicht ausgelöst.
- **Betrieb:** Die Registry-Secrets liegen bei der erneuten Namensprüfung
  weiterhin nur auf Repository-Ebene (`target/r34-secret-locations.json`).
  Zielsystem, Domain und HTTPS-Proxy bleiben offen.
- **Zusätzliche Prüfung:** Die vorhandene Codacy-Integration beanstandete
  Zeilenlängen in geänderten Markdown-Absätzen. Die Absätze sind umgebrochen;
  der Inhaltsvergleich bestätigt reine Whitespace-Änderungen. Codacy ist für
  `c04934d` erfolgreich. Keine Analyse-Regel wurde deaktiviert oder umgangen.
- **PR-Abnahme:** Der abschließende
  [CI](https://github.com/lordlamer/jknowledgeroot/actions/runs/35446310887)
  für PR-Head `c04934d` ist erfolgreich. Er baut den von GitHub erzeugten
  Test-Merge `5142f800562cfb85f91f3444b8b8763b28963bf7` und besteht 280
  Surefire-Tests, den JAR-/Chromium-Test, Containerstart/-neustart, HTTPS,
  Lastmessung, Sicherheitsprüfungen und Backup/Upgrade/Snapshot-Rollback.
  `dependency-graph` und `publish` bleiben erwartungsgemäß übersprungen.
- **Merge:** Nach erneutem Abgleich von Head, Basisbranch, erfolgreichen Checks
  und aktiven Regeln wurde der PR regulär durch `lordlamer` zusammengeführt:
  `6722957f58f53135a1ad9046b1b098d2d7a75bb1`. Keine fremde Review-Freigabe,
  keine Bypass-Akteure und keine zeitweise Abschaltung von Regeln. GitHub
  bestätigt den Merge und die weiterhin wirksamen Regeln. Nachweise:
  `target/r34-pr-final-before-merge.json`, `target/r34-pr-after-merge.json` und
  `target/r34-pr-final-ci-verify.log`.
- **Hauptbranch-Abnahme:** Der anschließende
  [CI](https://github.com/lordlamer/jknowledgeroot/actions/runs/35446832945)
  für `6722957` besteht vollständig: `verify` und `dependency-graph`
  erfolgreich, `publish` übersprungen. Erneut 280 Surefire-Tests und ein
  JAR-/Chromium-Test ohne Fehler oder übersprungene Tests; Container-/HTTPS-
  und Wiederherstellungstests erfolgreich. Der Lastlauf mit 1000 Seiten und
  einem/vier Workern liefert je 80 Requests ohne Fehler, p95 **47,95/83,80 ms**.
  OSV prüft 277 Paketversionen ohne Treffer; die OS-Scans prüfen 105 App- und
  149 Datenbankpakete ohne blockierende Befunde. Die Artefaktzuordnung besteht;
  GitHub akzeptiert Snapshot **101669381** mit 199 Maven-Paketen. Nachweise:
  `target/r34-master-ci-verify.log` und
  `target/r34-master-ci-dependency-graph.log`.
- **Grenzen:** Runner-Messungen, keine Kapazitätszusage für den Zielbetrieb.
  Niedrigere OS-Befunde sind weiterhin betrieblich zu bewerten.
  Kein Release-Tag, keine Veröffentlichung und keine Produktionsfreigabe.
  Die Abnahmenachweise selbst ändern den damals geprüften Anwendungscode und
  Workflow nicht; die nachfolgenden Funktionen R35/R36 benötigen einen neuen CI-Lauf.

### R35 – Verschieben durch berechtigte Bearbeiter

- [x] Lokal umgesetzt und geprüft am 19. September 2026.
- **Entscheidung:** Angemeldete Bearbeiter dürfen eine Seite samt Unterseiten
  verschieben, wenn sie die Ausgangsseite und die Zielseite bearbeiten dürfen.
  Direkte, geerbte und Gruppenrechte gelten; Leserecht allein reicht nicht.
- **Umgesetzt:** Menü für Bearbeiter, sichtbarkeitsgefilterte Zielauswahl und
  erneute Berechtigungsprüfung beim Absenden nach Erwerb der Struktursperren.
  Gäste bleiben ausgeschlossen. Auf der obersten Ebene bleiben wirksame Rechte
  als lokale Freigaben erhalten; das Verschieben dorthin ist wie das Anlegen
  einer Hauptseite für angemeldete Bearbeiter möglich.
- **Abnahme:** Tests für fehlende Ausgangs-/Zielrechte, entzogene Rechte und
  Gruppenmitgliedschaft, geerbte Zielrechte, unsichtbare Ziele und Gastzugriff.
  Der echte Browser prüft das deaktivierte Ziel mit Leserecht und die erfolgreiche
  Verschiebung nach Vergabe von Bearbeitungsrechten. Bestehende Prüfungen für
  Unterbaum, Historie, Revisionskonflikte und parallele Verschiebungen bleiben aktiv.
- **Geprüft:** Vollständiges `verify` mit 296 erfolgreichen Surefire-Tests und
  einem erfolgreichen JAR-/Chromium-Test, keine Fehler oder übersprungenen Tests.
  Darunter 14 Tests in `ProductFunctionsIntegrationTest`. Nachweis:
  `target/r35-r36-verify.log`. Noch nicht gehostet geprüft.

### R36 – Passwort vergessen per bestätigter Mailadresse

- [x] Lokal umgesetzt und geprüft am 19. September 2026.
- **Entscheidung:** Selbstbedienungs-Reset per E-Mail ergänzen. Bestehende
  Mailadressen gelten erst nach Bestätigung als geeignet.
- **Umgesetzt:** Bestätigung aus dem Profil mit aktuellem Passwort; öffentliche
  neutrale Reset-Anforderung; zweifache Eingabe des neuen Passworts; Ende alter
  Anmeldungen und Änderungsbenachrichtigung. Adressänderungen im Profil oder in
  der Benutzerverwaltung entfernen Bestätigung und ausstehende Links.
- **Schutz:** Zufällige Einmal-Tokens mit 30 Minuten Gültigkeit, ausschließlich
  Digests in Datenbank und JDBC-Sitzungen, getrennte persistente Quoten, CSRF,
  feste HTTPS-Origin, keine Token-Ausgabe im Formular, keine Änderung durch GET.
  Gleichzeitiger Gebrauch eines Links kann nur einmal erfolgreich sein.
- **Einrichtung:** Standardmäßig aus; SMTP und öffentliche URL sind konfigurierbar.
  Migration `1.0.13-account-recovery`, Boot-verwalteter Mail-Starter und begrenzter
  asynchroner Versand. Bedienung und Grenzen in
  [account-recovery.md](account-recovery.md).
- **Abnahme:** Integrationstests für Verifikation/Reset, Ablauf, erneute Ausstellung,
  Replay, geänderte Konten, neutrale Antworten, Quoten, Versandfehler und parallele
  Nutzung. Chromium prüft Profilbestätigung, echten lokalen SMTP-Empfang, Reset
  und erneute Anmeldung am gepackten JAR. Keine Mails an externe Empfänger.
- **Geprüft:** Vollständiges `verify` mit 296 Surefire-Tests und einem
  JAR-/Chromium-Test erfolgreich, darunter zehn Recovery-Integrationstests und
  zwei Konfigurationstests. Nach abschließender SMTP-Servernamenprüfung wurde
  das JAR erneut gebaut und mit Konfigurations- sowie JAR-/Chromium-Test geprüft;
  ebenfalls erfolgreich. Die mobile Reset-Ansicht wurde visuell kontrolliert.
  Aktualisierter Dependency-Baum und OSV-Scan: 282 Paketversionen, null Treffer.
  Compose-Konfiguration mit Testwerten und `git diff --check` ohne Fehler.
  Nachweise: `target/r35-r36-verify.log`, `target/r35-r36-final-check.log`,
  `target/r35-r36-dependency-audit.log`, `target/dependency-audit.json` und
  `target/product-password-recovery.png`.
- **Grenzen:** Warteschlange ist nicht dauerhaft. Tatsächliche Zustellung und
  Absenderkonfiguration im Zielbetrieb bleiben vor Aktivierung zu prüfen.
  Kein neuer gehosteter CI-Lauf und keine Produktionsfreigabe.

### R37 – Gehostete CI nach PR #263 wiederherstellen

- [x] Lokal umgesetzt und geprüft am 18. Oktober 2026.
- **Befund:** PR #263 (`dae3244`, 27. September 2026) bringt R35/R36 sowie
  weitere Oberflächenänderungen auf `master`: Dialog zum Hochladen von Anhängen
  mit Mehrfachauswahl, Anzeige und Löschen von Anhängen, überarbeitete
  Suchergebnisseite, Verschiebe-Dialog mit Start am aktuellen Standort,
  angepasste Historien-/Vergleichsansicht. Die gehosteten Läufe
  [36322263730](https://github.com/lordlamer/jknowledgeroot/actions/runs/36322263730)
  (PR) und
  [36322599460](https://github.com/lordlamer/jknowledgeroot/actions/runs/36322599460)
  (`master`) scheitern im Schritt „Verify application and build container“.
  Lokal reproduziert: 302 Surefire-Tests bestehen, `ApplicationSmokeIT` bricht
  mit einer Playwright-Strict-Mode-Verletzung ab. Der Locator für das
  Verschiebeziel „Browser move destination“ trifft seit dem neuen Dialog zwei
  Links: den Eintrag der Seitenleiste und den gleichnamigen Eintrag der
  Zielliste.
- **Prozessbefund:** Der PR wurde sechs Minuten nach Start des CI-Laufs
  zusammengeführt; der erforderliche Check `verify` war zu diesem Zeitpunkt
  nicht erfolgreich und ist für den Merge-Commit als fehlgeschlagen
  verzeichnet. Die in [repository-protection.md](repository-protection.md)
  beschriebene Regel hat den Merge damit praktisch nicht verhindert. Vor einem
  Release ist zu klären, wie dieser Merge möglich war (Administrator-Bypass
  oder Merge vor Abschluss des Checks), und die Regel entsprechend zu prüfen.
- **Umgesetzt:** Der Browser-Test wählt das Ziel ausschließlich innerhalb der
  Zielliste des Dialogs. Zusätzlich wartet er nach Suche und Zielauswahl auf
  die von HTMX gesetzte URL und klickt „Move here“ erst, wenn der Button im
  neuen Inhalt aktiviert ist: HTMX setzt die URL kurz vor dem abgeschlossenen
  Austausch von `#content`, sodass ein sofortiger Klick noch den deaktivierten
  Button der vorherigen Ansicht traf. Dieselbe Synchronisation gilt für den
  Verschiebe-Ablauf des Bearbeiters. Debug-Ausgaben bestätigten, dass der
  Server den Button für ein gültiges Ziel aktiviert ausliefert; Anwendungscode
  und Templates bleiben unverändert. `.env.example` und
  `config/application-local.properties.example` sind jetzt versioniert; das
  README verwies bisher auf nicht eingecheckte Dateien. Beide enthalten
  ausschließlich Platzhalterwerte.
- **Geprüft:** Vollständiges lokales `clean verify` auf `dae3244` vor der
  Korrektur reproduziert den CI-Fehler: 302 Surefire-Tests erfolgreich,
  JAR-/Chromium-Test fehlgeschlagen. Nach der Korrektur besteht das
  vollständige `clean verify` mit **302 Surefire-Tests und einem
  JAR-/Chromium-Test, keine Fehler oder übersprungenen Tests** (Temurin 25+36
  unter Windows, Docker-Engine 29.8.0). `git diff --check` ohne Befund.
  Nach dem Dependency-Update besteht ein weiteres vollständiges `clean verify`
  mit denselben 302 Surefire-Tests und dem JAR-/Chromium-Test; der OSV-Scan
  auf dem neu aufgelösten Baum ist ohne Treffer. Mit dem RustFS-Fixture besteht
  ein drittes vollständiges `clean verify` erneut mit 302 Surefire-Tests und dem
  JAR-/Chromium-Test; das MinIO-Image wird dabei nicht mehr benötigt.
  Container-, Proxy-, Last- und Wiederherstellungsschritte der CI wurden lokal
  nicht wiederholt; sie laufen im gehosteten Lauf für den Commit.
- **Dependency-Update:** Der am 18. Oktober 2026 wiederholte OSV-Scan meldete
  für `dae3244` **16 Zuordnungen bei 282 Paketversionen**: Jackson 2.21.5 und
  3.1.5 (Boot-verwaltet) sowie DOMPurify 3.4.15; der CI-Schritt „Audit Maven
  and frontend dependencies“ wäre damit auch nach der Testkorrektur
  gescheitert, GitHub meldete sechs offene Dependabot-Funde. Abweichend von
  der sonst getrennten Vorgehensweise wurde das Update auf Wunsch im selben
  Branch umgesetzt: POM-Properties `jackson-2-bom.version` 2.21.8 und
  `jackson-bom.version` 3.1.8 (neueste Patchstände derselben Minor-Linie,
  Überschreibung wie bei Tomcat), DOMPurify 3.4.17 im Frontend-Lockfile.
  Danach: **282 Paketversionen, null Zuordnungen, Exitcode 0**. Details und
  Einordnung in [dependencies.md](dependencies.md).
- **Testfixture ersetzt:** Der gehostete Lauf für den Branch scheiterte in
  `StorageDriversTest` mit „Can't get Docker image:
  quay.io/minio/minio:RELEASE.2025-04-22T22-12-26Z“. MinIO hat seine
  öffentlichen Images zurückgezogen: Docker Hub löschte `minio/minio` Mitte
  September 2026, quay.io verlangt seit dem 24. September eine Anmeldung;
  `docker manifest inspect` findet weder das gepinnte Tag noch `latest`. Lokal
  bestanden die Tests nur dank des zwischengespeicherten Images. Adobe S3Mock
  5.2.3 wurde geprüft und verworfen: `CompleteMultipartUpload` des
  MinIO-Java-SDK 9.0.3 ohne Teil-Prüfsummen scheitert dort mit `BadRequest`
  ([S3Mock #3034](https://github.com/adobe/S3Mock/issues/3034), laut Melder
  auch in 5.2.0 noch offen). Das Fixture für Tests und Entwicklungs-Compose ist
  jetzt **RustFS 1.0.3** (Apache-2.0, MinIO-kompatible S3-API), per Digest
  gepinnt in `org.knowledgeroot.test.StorageImage` und `docker-compose.yaml`;
  Port 9000, Zugangsdaten über `RUSTFS_ACCESS_KEY`/`RUSTFS_SECRET_KEY`, in
  Tests mit `RUSTFS_UNSAFE_BYPASS_DISK_CHECK=true` wegen des
  Overlay-Dateisystems. Alle 13 Storage-Tests bestehen dagegen, darunter
  11-MiB-Multipart, gleichzeitige Uploads und der entfernte Bucket. RustFS ist
  keine Betriebsempfehlung; Produktion ist nicht betroffen, da
  [production.md](production.md) keinen MinIO-Server voraussetzt und ein
  externer S3-Dienst eine eigene Auswahl bleibt. Quellen:
  [Docker-Hub-Löschung](https://github.com/dandi/dandi-cli/pull/1921),
  [quay.io-Anmeldepflicht](https://byteiota.com/minio-docker-hub-quay-anonymous-pull-fix/).
- **Lastszenario angepasst:** Nach dem Fixture-Wechsel scheiterte der gehostete
  Lauf im Warmup des Lastlaufs (`2 !== 0`): Das Szenario `guest-search-empty`
  erwartete den Text „0 results“, den die in PR #263 neu gestaltete Suchseite
  nicht mehr ausgibt; sie zeigt stattdessen „No results for …“. Das Szenario
  prüft jetzt diesen Text. Übrige Szenarien (öffentliche/private Inhalte,
  Seitenleiste, 403 für Gäste) blieben im Warmup fehlerfrei.
- **Container-OS-Korrektur:** Die lokale Nachbildung der verbleibenden
  CI-Schritte zeigte in App- und Datenbankimage den hohen Befund
  CVE-2026-84782 (`openssl`/`libssl3t64` 3.0.13-0ubuntu3.15, Fix
  3.0.13-0ubuntu3.16). Beide Dockerfiles aktualisieren die zwei Pakete in der
  bestehenden Update-Schicht auf die feste Ubuntu-Version. Danach bestehen
  beide OS-Scans ohne blockierende Funde (App 105 Pakete, 27 MEDIUM/vier LOW;
  Datenbank 149 Pakete, 40 MEDIUM/sieben LOW), der Deploy-Smoke-Test
  einschließlich Neustart, der Lastlauf (80 Requests je Stufe ohne Fehler,
  p95 97,19/100,62 ms lokal), die Wiederherstellungskette 12.2.2 → 12.3.3 →
  12.2.2 und die Artefaktzuordnung mit `--with-audits`. Die seit September
  hinzugekommenen mittleren Befunde sind in [image-security.md](image-security.md)
  festgehalten und vor einer Freigabe zu bewerten.
- **Hauptbranch-Abnahme:** PR #264 wurde am 19. Oktober 2026 nach erfolgreichem
  Pflicht-Check `verify` für den PR-Kopf `a05f2c3` regulär zusammengeführt
  (Squash-Commit `2f3f345`). Der anschließende
  [CI-Lauf 39210160225](https://github.com/lordlamer/jknowledgeroot/actions/runs/39210160225)
  für `master` besteht vollständig: `verify` und `dependency-graph`
  erfolgreich, `publish` übersprungen. Damit sind Testsynchronisation,
  Dependency-Update, RustFS-Fixture, Lastszenario und OpenSSL-Korrektur
  gehostet bestätigt; der Abhängigkeitsgraph ist für den neuen Stand
  übermittelt. Kein Release-Tag und keine Veröffentlichung.
- **Grenzen:** Die neuen Oberflächenfunktionen aus PR #263 haben außer dem
  bestehenden JAR-/Chromium-Test keine eigene dokumentierte Abnahme; die
  praktische Prüfung mit eigenen Inhalten steht im
  [Abnahmeprotokoll](operational-acceptance.md). Die Dependabot-Meldungen
  für `master` schließen sich erst mit der erneuten Graph-Übermittlung nach
  dem Merge. Gehostete Bestätigung, Release-Tag und Produktionsfreigabe
  stehen aus.

### R38 – Basisimages aktualisieren und Update-Schichten entfernen

- [x] Lokal umgesetzt und geprüft am 19. Oktober 2026.
- **Anlass:** Die OS-Scans aus R37 zeigten in beiden Images mittlere Befunde
  mit verfügbarem Ubuntu-Fix (Perl, DBI, FreeType, libpng) sowie die in R19/R37
  manuell nachgezogenen glibc- und OpenSSL-Korrekturen. Seit dem 17. Oktober
  2026 stehen ein offizielles Temurin-Tag `25.0.4.1_1-jre-noble` und ein neu
  gebauter MariaDB-12.3.3-Digest bereit, die alle diese Stände enthalten.
- **Umgesetzt:** Beide Dockerfiles pinnen die neuen Digests. Die
  JRE-Archiv-Buildstufe mit Prüfsummen und die gezielten `apt`-Update-Schichten
  entfallen; Paketentfernungen, Benutzer, Labels, Healthcheck und Entrypoint
  bleiben unverändert. `DatabaseImage` verwendet den neuen MariaDB-Digest.
  `release-metadata.mjs` prüft weiterhin JRE 25.0.4.1+1, MariaDB 12.3.3 und
  glibc 2.39-0ubuntu8.9 und besteht ohne Änderung. Details in
  [image-security.md](image-security.md).
- **Geprüft:** Vollständiges `clean verify` mit **302 Surefire-Tests und einem
  JAR-/Chromium-Test** gegen den neuen Datenbankdigest; Containerbuild,
  Nutzerprüfung und Deploy-Smoke-Test einschließlich Neustart; beide OS-Scans
  **ohne blockierende Funde** (App 105 Pakete, 23 MEDIUM/vier LOW; Datenbank
  149 Pakete, 28 MEDIUM/sieben LOW); Artefaktzuordnung mit `--with-audits`;
  Lastlauf 1000 Seiten mit 80 Requests je Stufe ohne Fehler (p95 93,67/98,28 ms
  lokal); Wiederherstellungskette 12.2.2 → 12.3.3 → 12.2.2. Gehosteter Lauf
  siehe Hauptbranch-Abnahme.
- **Restbefunde:** Für keinen verbleibenden Befund gibt es eine Ubuntu-Korrektur.
  [container-findings.md](container-findings.md) und
  [database-findings.md](database-findings.md) enthalten je Befund die geprüfte
  Erreichbarkeit (PCRE2, GnuTLS, dash, glibc, tar, zlib, LOW-Pakete) und die
  offene Spalte für die Betreiberentscheidung. Vorgeschlagene Regel für das
  Abnahmeprotokoll: mittlere Befunde ohne verfügbaren Fix gelten als akzeptiert,
  wenn die betroffene Funktion in den Containern nicht erreichbar ist; Prüfung
  vor jedem Release und monatlich; HIGH/CRITICAL lösen sofort einen Rebuild aus.
  Die Entscheidung dazu ist nicht Teil dieses Eintrags.
- **Hauptbranch-Abnahme:** PR #266 wurde am 19. Oktober 2026 nach erfolgreichem
  Pflicht-Check `verify` regulär zusammengeführt (Squash-Commit `00cebae`).
  Der anschließende
  [CI-Lauf 39236347454](https://github.com/lordlamer/jknowledgeroot/actions/runs/39236347454)
  für `master` besteht vollständig: `verify` und `dependency-graph`
  erfolgreich, `publish` übersprungen. Die neuen Basisdigests sind damit
  gehostet bestätigt. Kein Release-Tag und keine Veröffentlichung.
- **Grenzen:** Lokal Windows/x64 für Maven und Linux/amd64 für Container; arm64
  ist in beiden Digests enthalten, aber nicht als laufendes Deployment
  abgenommen. Kein Tag, keine Veröffentlichung, keine Produktionsfreigabe.

### R39 – Release-Kandidat v1.0.0-rc.2 getaggt und veröffentlicht

- [x] Durchgeführt am 19. Oktober 2026.
- **Ablauf:** Annotierter Tag `v1.0.0-rc.2` auf `4620661` nach grünem
  Master-Lauf gesetzt. Der
  [Tag-Lauf 39252289002](https://github.com/lordlamer/jknowledgeroot/actions/runs/39252289002)
  bestand Tag-/Abstammungsprüfung, Prüfung der Umgebung `release` und das
  vollständige `verify`; der Publish-Job wartete auf die Bestätigung durch
  `lordlamer` und veröffentlichte danach die beiden geprüften Images.
- **Registry:** `lordlamer/knowledgeroot:v1.0.0-rc.2` und
  `sha-4620661…` mit Digest `sha256:133cd6896b1e74487468b3b9215f6293c253e360bccf56bb5bbf1ba7de3e2d7f`;
  `database-v1.0.0-rc.2` und `database-sha-4620661…` mit Digest
  `sha256:fc7a5d37c2f55b706fca664e454b9687b9defb7ebd7e27b54eda95cb4583f469` (jeweils 13:09 UTC).
  Für Deployments ausschließlich diese Digests als `KR_APP_IMAGE` und
  `KR_DB_IMAGE` verwenden.
- **Befunde:** Das Docker-Hub-Tag `latest` zeigte am 19. Oktober noch auf ein Image vom
  21. Februar 2026 aus der früheren Pipeline; der Workflow setzte es damals
  absichtlich nicht; seit R40 setzt ihn jeder grüne Master-Lauf. Die
  Docker-Hub-Secrets lagen beim Publish auf
  Repository-Ebene, wo sie seit R40 auch benötigt werden. Die
  CI-Artefakte (Release-Manifest, Images, Scanberichte) verfallen nach drei
  beziehungsweise 14 Tagen und sind vor Ablauf dauerhaft zu archivieren.
- **Grenzen:** Ein Kandidat ist kein `v1.0.0` und keine Produktionsfreigabe.
  Die betrieblichen Abnahmen aus der Checkliste bleiben bestehen.

### R40 – master automatisch als `latest` veröffentlichen

- [x] Umgesetzt am 23. Oktober 2026; gehosteter Nachweis mit dem nächsten
  Merge auf `master`.
- **Entscheidung:** Der Maintainer will jeden gemergten Stand ohne Freigabe auf
  Docker Hub haben. `latest` und `database-latest` bedeuten deshalb „letzter
  grüner Master-Lauf“, nicht „letzte freigegebene Version“. Tags `v*` erhalten
  weiterhin ihre Versions- und Commit-Images über den bestätigten Job `publish`.
- **Umgesetzt:** Der Verify-Job speichert die geprüften Images jetzt auch bei
  Pushes auf `master` als Artefakt. Der neue Job `publish-master` läuft ohne
  Umgebung mit den Repository-Secrets, lädt dieses Artefakt und setzt
  `latest`/`database-latest`. Er überspringt die Veröffentlichung, wenn `master`
  beim Publizieren bereits einen neueren Commit hat, und serialisiert sich über
  eine Concurrency-Gruppe. Die Umgebung `release` und das Schutzskript bleiben
  unverändert und gelten nur für Tags. Die Image-Revision steht weiterhin im
  Label `org.opencontainers.image.revision`.
- **Doku:** [release.md](release.md), [production.md](production.md) und
  [repository-protection.md](repository-protection.md) beschreiben die neue
  Bedeutung von `latest` und den Verbleib der Secrets auf Repository-Ebene.
- **Grenzen:** `latest` ist kein Freigabestand und für produktive Deployments
  ungeeignet; dort gelten Digests. Jeder Master-Push belegt zusätzlich
  Artefaktspeicher für drei Tage. Ein auf das Repository begrenztes
  Docker-Hub-Token ist empfohlen, aber noch nicht eingerichtet.
### R41 – OGNL-Befund durch Ausschluss beheben

- [x] Lokal umgesetzt und geprüft am 23. Oktober 2026.
- **Befund:** Der Scan-Schritt „Audit Maven and frontend dependencies“ scheitert
  seit dem 21. Oktober 2026 an GHSA-crwc-vw2r-qr6m in `ognl:ognl 3.3.4`
  (transitiv über Thymeleaf 3.1.5, Fix erst in OGNL 3.4.13).
- **Umgesetzt:** OGNL wird im `dependencyManagement` von `org.thymeleaf:thymeleaf`
  ausgeschlossen. Der Spring-Dialekt wertet Ausdrücke nur mit SpringEL aus und
  lädt den OGNL-Pfad nicht; Begründung in [dependencies.md](dependencies.md).
- **Geprüft:** OSV-Scan mit **280 Paketversionen ohne Treffer**; vollständiges
  `clean verify` mit **302 Surefire-Tests und einem JAR-/Chromium-Test**
  erfolgreich, keine `NoClassDefFoundError`. Gehosteter Nachweis mit dem PR.
- **Grenzen:** Gilt nur, solange Thymeleaf über die Spring-Integration läuft.

### R42 – Release-JAR als GitHub-Release veröffentlichen und 1.0.0-rc.3 vorbereiten

- [x] Umgesetzt am 25. Oktober 2026 und mit dem Tag `v1.0.0-rc.3` gehostet
  nachgewiesen.
- **Ziel:** Die geprüfte JAR soll ohne Docker und ohne GitHub-Anmeldung unter
  einer stabilen Adresse herunterladbar sein, etwa für den Link auf der Homepage.
  Workflow-Artefakte eignen sich dafür nicht (Anmeldung, drei Tage Aufbewahrung,
  keine feste Adresse).
- **Umgesetzt:** `scripts/release-assets.mjs assemble` stellt im Verify-Job aus
  dem endgültigen Manifest JAR, `release-manifest.json`, `dependency-audit.json`,
  beide OS-Scan-Zusammenfassungen und `SHA256SUMS` unter `target/release-assets/`
  zusammen. Die JAR-Prüfsumme muss dem Manifest entsprechen; veränderter
  Arbeitsbaum, ungeprüfte Audits, abweichender Tag oder fehlende Nachweise
  brechen ab. Bei Tags wird das Verzeichnis als Artefakt `release-assets`
  gesichert. Der Publish-Job lädt es, erzeugt nach dem Registry-Push mit
  `gh release create --verify-tag` ein GitHub-Release zum Tag, hängt die Assets
  an und schreibt JAR-Prüfsumme, beide Registry-Digests, Revision und Laufzeiten
  in die Notizen (`notes`-Modus); Vorabversionen werden als Pre-Release markiert,
  ein vorhandenes Release nur um Assets ergänzt. Details in
  [release.md](release.md#github-release-und-jar-download).
- **Rechte:** Nur der Tag-Publish-Job erhält `contents: write`; er läuft weiterhin
  hinter der Umgebung `release`, und die Rulesets schützen `master` sowie
  bestehende `v*`-Tags. Die Schutzprüfung bleibt lesend
  ([repository-protection.md](repository-protection.md)).
- **Version:** Kandidat `1.0.0-rc.3` in POM, beiden Dockerfiles, README,
  Installations-, Release- und Abnahmedokumentation; `installation.md` nennt
  statt des veralteten Snapshot-Namens die versionierte JAR und den Download.
- **Geprüft:** `node --test scripts/release-assets.test.mjs` mit vier Tests
  (Zusammenstellung und Prüfsummenformat, abgelehnte Manifeste und fehlende
  Nachweise, Pre-Release-Erkennung, Notizen mit Digests) erfolgreich; der Test
  läuft auch im Verify-Job vor dem Zusammenstellen. Workflow mit actionlint
  geprüft.
- **Gehosteter Nachweis:** PR #269 bestand `verify` einschließlich des neuen
  Zusammenstellungsschritts. Nach dem Merge (`46c5aa0`) veröffentlichte der
  [Tag-Lauf 40180456687](https://github.com/lordlamer/jknowledgeroot/actions/runs/40180456687)
  nach Bestätigung der Umgebung die Images `v1.0.0-rc.3`
  (`sha256:f9f483af…`) und `database-v1.0.0-rc.3` (`sha256:04634a6d…`) und das
  [GitHub-Release v1.0.0-rc.3](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.0.0-rc.3)
  als Pre-Release mit sechs Assets. Die heruntergeladene JAR besteht
  `sha256sum -c SHA256SUMS`, ihre Prüfsumme und die eingebetteten Builddaten
  (Version, Revision) stimmen mit dem Manifest überein, und die Digests in den
  Notizen entsprechen den Registry-Digests der Tags. Die JAR startet lokal mit
  Java 25 gegen MariaDB 12.3 in 12,5 s; Health `UP`, Anmeldung mit den
  Demo-Zugangsdaten erfolgreich. Der parallele `master`-Lauf hat `latest`
  mit abweichendem Digest aus einem eigenen Build desselben Commits veröffentlicht.
- **Nachtrag:** GitHubs generierte Notizen beziehen sich auf das vorherige
  *Release*, nicht auf den vorherigen Tag. Da `v1.0.0-rc.2` kein Release hatte,
  listeten sie zunächst sämtliche PRs seit 2020; die Notizen von rc.3 wurden
  per API auf den Bereich seit `v1.0.0-rc.2` gekürzt. Der Publish-Job übergibt
  künftig den vorherigen `v*`-Tag der Historie als `--notes-start-tag` und
  lädt dafür die Tags mit (`fetch-depth: 0`).
- **Grenzen:** Keine Signatur der Assets; die Prüfsumme belegt nur die
  Übereinstimmung mit dem CI-Build. Die JAR benötigt Java 25 und eine eigene
  MariaDB; das Image bleibt der empfohlene Weg. `--generate-notes` übernimmt
  die PR-Titel seit dem vorherigen `v*`-Tag ungefiltert.

### R43 – Manuelle Release-Freigabe entfernen

- [x] Umgesetzt am 25. Oktober 2026.
- **Entscheidung:** Der Eigentümer will Releases nicht mehr manuell bestätigen.
  Der bisherige Klick in der Umgebung `release` war beim alleinigen Entwickler
  ein zweiter Schritt desselben Kontos nach dem bewussten Tag-Push; die
  Registry-Secrets lagen ohnehin auf Repository-Ebene, sodass die Umgebung sie
  nicht zusätzlich schützte.
- **Umgesetzt:** Der Job `publish` läuft ohne `environment`. Die beiden
  Schritte der lesenden Schutzprüfung im Verify- und Publish-Job sowie
  `scripts/release-protection.mjs` samt Test sind entfernt; die dafür
  benötigte Berechtigung `actions: read` entfällt in beiden Jobs. Die
  API-Konfigurationen unter `.github/environments/` sind gelöscht, ebenso die
  Umgebung `release` auf GitHub (sie enthielt keine Secrets oder Variablen).
- **Verbleibende Sicherungen:** `publish` startet nur für Tags `v*` auf
  Commits aus `origin/master` nach vollständigem `verify`; der Tag muss der
  Maven-Version entsprechen, Arbeitskopie sauber und Audits bestanden. Die
  Rulesets gegen Umschreiben von `master` und bestehenden `v*`-Tags bleiben
  aktiv. PRs erhalten weiterhin keine Registry-Zugangsdaten.
- **Doku:** [repository-protection.md](repository-protection.md) beschreibt
  das neue Modell, die Folgen eines versehentlichen Tags und den Weg zurück zu
  einer Bestätigung; [production.md](production.md), [release.md](release.md)
  und das [Abnahmeprotokoll](operational-acceptance.md) sind angepasst.
- **Geprüft:** Workflow mit actionlint 1.7.7 geprüft; `node --test
  scripts/release-assets.test.mjs` weiterhin erfolgreich. Keine Veränderung
  an Build, Tests oder Images.
- **Grenzen:** Ein versehentlich oder von einem kompromittierten Rechner
  gepushter Tag veröffentlicht nach dem Verify-Lauf ohne Rückfrage. Der Tag
  selbst lässt sich danach nicht löschen; Docker-Hub-Tags und GitHub-Release
  müssten von Hand entfernt werden. Ein gehosteter Nachweis des Tag-Laufs ohne
  Umgebung steht mit dem nächsten Tag an.

### R44 – JSON-Client-API für die mobile App

- [x] Umgesetzt und lokal geprüft am 30. Oktober 2026; gehosteter Nachweis mit
  dem Merge-Lauf.
- **Ziel:** Die Flutter-App bekommt eine JSON-Schnittstelle unter `/api/v1`,
  die dieselben Domänendienste, Berechtigungsprüfungen, Revisionskontrollen und
  Eingabegrenzen wie die Web-UI verwendet. Die bisherige REST-API bleibt
  unverändert.
- **Umgesetzt:** Sitzung und CSRF wie in der Web-UI (`GET /session`,
  `POST /auth/login` mit Loginquoten, Sitzungs- und Token-Rotation,
  `POST /auth/logout`, `POST /auth/forgot-password`); Seitenbaum mit
  Nachladen, Favoriten, Suche mit Ausschnitten, Seiten lesen/anlegen/ändern/
  löschen/verschieben mit Revisionsprüfung, Kommentare, Anhänge, Verlauf mit
  Vergleich und Wiederherstellung, Freigaben, Profil und Passwortwechsel sowie
  Benutzer-/Gruppenverwaltung für Administratoren. Geschützte Routen antworten
  ohne Anmeldung mit `401` statt Login-Redirect; Fehler sind
  `application/problem+json`. Beschreibung in [client-api.md](client-api.md).
- **Begleitende Korrekturen:** Migration `1.0.14-utf8mb4` stellt die
  Basistabellen auf `utf8mb4` um (Emoji); ungültiger JPQL-Alias in
  `GroupImpl.isGroupExist`; `findById` von Benutzern und Gruppen liefert
  `null` statt NPE; der Sanitizer behält `pre` und `hr`.
- **Review vor dem Merge:** Versionsangabe der Sitzung kommt aus den
  Build-Informationen statt aus einem veralteten Vorgabewert; die Migration
  nennt die Kollation ausdrücklich, damit das Ergebnis nicht von der
  Serverkonfiguration abhängt, und das Upgrade-Kapitel beschreibt die
  Dublettenprüfung für Bestände mit `utf8_general_ci`; beim Aktualisieren von
  Benutzern behält ein ausgelassenes `admin`-Feld den bisherigen Wert wie
  `active`; `FileInfo` liefert die ID des Hochladenden statt eines immer
  leeren Feldes.
- **Geprüft:** `ClientApiIntegrationTest` (13 Tests gegen MariaDB 12.3:
  Anmeldung, CSRF, Berechtigungen, Revisionen, Anhänge, Freigaben, Verwaltung,
  Emoji, Suche) und `SanitizerTest`; gesamte Maven-Testsuite lokal
  erfolgreich.
- **Grenzen:** Die API hat keine eigenen Tokens; sie nutzt Sitzungscookie und
  CSRF-Header. Zeitstempel tragen den Zeitzonen-Offset des Servers. Die
  utf8mb4-Umstellung baut die Tabellen neu auf und kann bei Dubletten unter der
  neuen Kollation abbrechen.

### R45 – App-Basisimage mit libbrotli1-Korrektur

- [x] Lokal umgesetzt und geprüft am 30. Oktober 2026.
- **Anlass:** Der gehostete Scan für PR #272 blockierte mit
  `CVE-2026-111497` (HIGH, `libbrotli1`), Ubuntu-Fix `1.1.0-2ubuntu0.1`
  verfügbar. Nach der Regel aus R38 löst ein HIGH-Befund sofort einen Rebuild
  aus.
- **Umgesetzt:** Das Dockerfile pinnt den Temurin-Build vom 27. Oktober 2026
  (`sha256:ce8543dd…`) mit korrigierter `libbrotli1` und neuerem `zlib1g`;
  JRE, glibc und OpenSSL sind unverändert. Datenbankimage und Testfixture
  bleiben auf R38. Details in [image-security.md](image-security.md).
- **Geprüft:** JAR mit Revision gebaut, Container gebaut, lokaler OS-Scan
  **105 Pakete, 23 MEDIUM und vier LOW, keine blockierenden Funde**; genau die
  Befunde zu `libbrotli1` und `zlib1g` sind gegenüber R38 verschwunden.
  Gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Für `mariadb:12.3.3` liegt ebenfalls ein neuer Digest vor; er
  wird erst übernommen, wenn der Datenbankscan eine Korrektur verlangt oder
  die nächste Aktualisierungsrunde ansteht.

### R46 – Guava- und snappy-java-Advisories über MinIO beheben

- [x] Lokal umgesetzt und geprüft am 30. Oktober 2026.
- **Anlass:** Der gehostete Abhängigkeitsscan blockierte mit vier am
  27. Oktober 2026 veröffentlichten Advisories (drei HIGH, eine MODERATE) für
  Guava 33.6.0 und snappy-java 1.1.10.8, beide nur transitiv über
  `io.minio:minio 9.0.3`.
- **Umgesetzt:** `dependencyManagement` setzt Guava 33.7.2-jre und snappy-java
  1.1.10.12; Begründung und Advisories in
  [dependencies.md](dependencies.md#erneute-prüfung-am-30-oktober-2026-r46).
- **Geprüft:** Abhängigkeitsscan **280 Paketversionen, null Zuordnungen**;
  Dependency-Baum zeigt die neuen Versionen unter MinIO; MinIO- und
  Dateispeichertests bestehen. Gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Erzwungene Versionen unterhalb von MinIO; bei einem
  MinIO-Update die Überschreibungen prüfen und entfernen, sobald sie
  überflüssig sind.

### R47 – Wartungsbranch `release/1.0` mit CI und Tag-Freigabe

- [x] Umgesetzt am 30. Oktober 2026.
- **Ziel:** 1.0.0 auf einem eigenen Branch stabilisieren und spätere
  1.0.x-Korrekturen per Backport veröffentlichen, während `master` die
  nächste Entwicklung (etwa die Client-API aus R44) aufnimmt.
- **Umgesetzt:** Branch `release/1.0` von `master` (`34fc81a`) angelegt. Der
  Workflow läuft jetzt auch für Pushes und Pull Requests auf `release/**`;
  die Tag-Prüfung akzeptiert Commits, die zu `origin/master` oder einem
  `origin/release/*`-Branch gehören. `latest` und die Graph-Übermittlung
  bleiben an `master` gebunden. Doku in [release.md](release.md),
  [production.md](production.md) und
  [repository-protection.md](repository-protection.md).
- **Geprüft:** Workflow mit actionlint 1.7.7; die Ancestry-Schleife lokal
  gegen `origin/master` und `origin/release/1.0` sowie gegen einen
  Fremd-Commit geprüft.
- **Grenzen:** `release/*` ist noch nicht durch Rulesets geschützt (keine
  PR-Pflicht, kein Force-Push-Schutz); die Erweiterung der bestehenden
  Rulesets ist in [repository-protection.md](repository-protection.md)
  beschrieben. Ein gehosteter Nachweis eines Tags vom Release-Branch steht mit
  dem ersten 1.0.x-Tag an.

### R48 – master auf 1.1.0-SNAPSHOT heben

- [x] Umgesetzt am 30. Oktober 2026.
- **Ziel:** `master` und die 1.0-Linie tragen unterschiedliche Versionen,
  damit `latest` und die Release-Tags nicht dieselbe Version teilen.
- **Umgesetzt:** POM und beide Dockerfiles auf `1.1.0-SNAPSHOT`; README und
  [release.md](release.md) beschreiben die Aufteilung. `release/1.0` bleibt
  bei `1.0.0-rc.3`, bis `v1.0.0` getaggt wird.
- **Geprüft:** `release-metadata.mjs --version` liest die neue Version;
  `release-assets.test.mjs` unverändert erfolgreich. Gehosteter Nachweis mit
  dem PR-Lauf; die Artefaktprüfung lehnt Tags auf SNAPSHOT-Versionen weiterhin
  ab.
- **Grenzen:** Ob die nächste Linie 1.1.0 oder etwas anderes wird, ist eine
  spätere Entscheidung; die Nummer ist ein Platzhalter.

### R50 – MariaDB Connector/J 3.5.11 für die Advisories vom 30. Oktober

- [x] Lokal umgesetzt und geprüft am 31. Oktober 2026.
- **Anlass:** Der gehostete Abhängigkeitsscan blockierte mit vier Advisories
  (drei MODERATE, eine LOW) für den Boot-verwalteten Treiber 3.5.10; alle
  setzen einen bösartigen Datenbankserver voraus.
- **Umgesetzt:** `mariadb.version` 3.5.11 im POM; Begründung in
  [dependencies.md](dependencies.md#erneute-prüfung-am-31-oktober-2026-r50).
- **Geprüft:** Abhängigkeitsscan **280 Paketversionen, null Zuordnungen**;
  Datenbanktests mit dem neuen Treiber erfolgreich. Gehosteter Nachweis mit
  dem PR-Lauf.
- **Grenzen:** Erzwungene Treiberversion neben dem Boot-BOM; bei einem
  Boot-Update die Property prüfen und entfernen, sobald sie überflüssig ist.

## 9. Version 1.1

Die 1.1-Linie bringt die Anmeldung mit zweitem Faktor (TOTP, Policy durch
Administratoren), Spaces mit je eigener Seitenstruktur, einen MCP-Server mit
OAuth-Anmeldung und das Graphit-Theme; die Client-API für die mobile App (R44)
ist bereits enthalten. Der erste Kandidat `1.1.0-rc.1` (R55) umfasst R49 bis
R54.

### R49 – Zweiter Faktor (TOTP) mit Policy, Anmeldung in zwei Schritten und Profil

- [x] Lokal umgesetzt und geprüft am 31. Oktober 2026.
- **Ziel:** Benutzer sollen sich wie in Atlas einen Authenticator-Token
  einrichten können; Administratoren legen fest, ob der zweite Faktor aus,
  optional, nur für Administratoren oder für alle erforderlich ist.
- **Umgesetzt (Teil 1 von 3):** TOTP nach RFC 6238, Base32, QR-Code als
  Inline-SVG (`zxing-core`), Wiederherstellungscodes, AES-GCM-Verschlüsselung
  der Secrets mit `KR_MASTER_KEY`, Changeset `1.0.15-second-factor`
  (`app_setting`, `user_second_factor`, `user_recovery_code`),
  `SecondFactorService` (Einrichtung, Bestätigung, Prüfung mit
  Einmalgültigkeit je Zeitschritt und Code, Entfernen) und `MfaSettings`
  (Policy `off`/`optional`/`required-for-admins`/`required`). Das
  Produktionsprofil verlangt den Schlüssel; Compose, Beispiel-Env, Smoke-Tests
  und Wiederherstellungsskripte setzen ihn. Beschreibung in
  [authentication.md](authentication.md#zweiter-faktor-totp).
- **Umgesetzt (Teil 2 von 3):** Anmeldung in zwei Schritten mit
  `SecondFactorPendingToken`, `SecondFactorGate`, Erfolgs-Handler und
  Gate-Filter (Umleitung auf `/mfa`, `401` für die API); `/mfa` mit
  Codeabfrage, Einrichtung mit QR-Code und einmaliger Anzeige der
  Wiederherstellungscodes, fünf Fehlversuche beenden die Sitzung;
  Profilseite `/profile/mfa` mit Einrichtung und Entfernen (Passwort und
  Code, gesperrt bei verpflichtender Policy); Admin-Seite `/admin/settings`
  für die Policy und Zurücksetzen eines Tokens in der Benutzerbearbeitung;
  Client-API mit `mfa.pending` im Login und `POST /api/v1/auth/mfa`.
  Beschreibung in [product-functions.md](product-functions.md#zweiter-faktor-authenticator-app)
  und [client-api.md](client-api.md).
- **Umgesetzt (Teil 3 von 3):** Einrichtung und Verwaltung über die Client-API:
  `POST /api/v1/auth/mfa/setup` und `/confirm` (beim erzwungenen ersten Login
  und aus dem Profil; die Bestätigung schließt eine ausstehende Anmeldung ab und
  rotiert das CSRF-Token), `GET /api/v1/profile/mfa` (Status, Policy, Pflicht)
  und `DELETE /api/v1/profile/mfa` (Passwort und Code, gesperrt bei
  verpflichtender Policy).
- **Geprüft:** `TotpTest` mit den RFC-6238-Vektoren, Drift-Fenster,
  Base32, otpauth-URI, Wiederherstellungscodes und SVG; `SecretCipherTest`
  (Roundtrip, fremder Schlüssel, manipulierte Daten, Produktionspflicht);
  `ProductionConfigTest` um den Schlüssel erweitert;
  `SecondFactorIntegrationTest` gegen MariaDB (Einrichtung mit erstem Code,
  verschlüsselte Ablage, Einmalgültigkeit von Codes und
  Wiederherstellungscodes, Entfernen, Policy-Speicherung und -Auswertung);
  `SecondFactorWebIntegrationTest` mit echten Sitzungen und CSRF-Cookies
  (Policy aus, Codeabfrage und Sperre der übrigen Routen, fünf Fehlversuche,
  Wiederherstellungscode, erzwungene Einrichtung, nur Administratoren,
  Profil-Einrichtung und -Entfernen, gesperrtes Entfernen, Admin-Policy und
  -Reset, API-Login mit zweitem Schritt, API-Einrichtung beim erzwungenen
  Login, API-Profilstatus und -Entfernen).
- **Grenzen:** Die mobile App beherrscht den zweiten Login-Schritt und die
  Einrichtung seit dem 1. November 2026 (knowledgeroot-app, PR #1).
  Bestehende Produktionsumgebungen müssen vor dem
  Upgrade `KR_MASTER_KEY` setzen. Kein Audit-Log; Einrichtung, Erfolg,
  Fehlschlag und Reset stehen im Anwendungslog.

### R51 – Spaces: Container mit eigenen Rechten (Teil 1 von 3)

- [x] Lokal umgesetzt und geprüft am 31. Oktober 2026.
- **Ziel:** Spaces wie in Confluence: je ein eigener Seitenbaum, eigene
  Freigaben als äußere Schranke vor den unveränderten Seitenrechten,
  Anlegen durch Berechtigte unabhängig von der Administratorrolle, eigene
  Homepage je Space.
- **Umgesetzt (Teil 1):** Changeset `1.0.16-spaces` (`space`,
  `space_permission` mit `view`/`edit`/`admin` für Benutzer, Gruppen,
  Gäste und alle Angemeldeten, `global_permission` für `create-space`,
  `page.space_id` mit Standard-Space `KR` für alle bestehenden Seiten);
  `SpaceRepository`/`SpaceService`; die Lesbarkeitsabfrage und
  `PagePermissionImpl` prüfen zuerst den Space, Hauptseiten erben vom Space
  und lassen sich auf lokale Freigaben umstellen; archivierte Spaces sind
  schreibgeschützt und nur für Verwalter sichtbar; Verschieben unter eine
  Seite eines anderen Space nimmt den Teilbaum mit; Seiten `/spaces`,
  `/spaces/new` und `/spaces/{id}/settings` (Name, Beschreibung, Homepage,
  Freigaben, Archivieren); globales Recht „Create spaces" unter
  Admin → Permissions; `KR_ALLOW_GUEST_ROOT_CREATION` entfällt zugunsten
  der Gastfreigabe am Space. Beschreibung in
  [access-control.md](access-control.md#spaces) und
  [product-functions.md](product-functions.md#spaces).
- **Geprüft:** `SpaceIntegrationTest` (Standard-Space, Space-Schranke vor
  Seitenrechten, Hauptseiten erben vom Space und Umstellung auf lokale
  Freigaben, archivierte Spaces, Anlegen per globalem Recht mit Homepage und
  Verwaltung, Verschieben über Space-Grenzen); `PagePermissionDatabaseTest`
  und `PageAccessWebTest` an das Space-Modell angepasst; `InstallationTest`
  prüft die Migration bestehender Daten.
- **Umgesetzt (Teil 2):** `CurrentSpace` merkt den gezeigten Space in der
  Sitzung; Umschalter in der Seitenleiste (`/spaces/open`) öffnet die
  Homepage oder die Space-Übersicht `/spaces/{id}`; die Seitenleiste listet
  die Hauptseiten des gezeigten Space (`listNavigationPages` mit Space),
  das Öffnen einer Seite wechselt den Space, der Breadcrumb beginnt mit dem
  Space; „Neue Seite" legt im gezeigten Space an (`/ui/page/new?space=`);
  Suche mit Space-Filter und Space-Schlüssel in den Treffern; Verschieben
  auf die oberste Ebene eines anderen Space (`space` im Dialog, Recht zum
  Anlegen von Hauptseiten nötig); `GET /api/v1/tree` nimmt `space`. Die
  Layout-Attribute sind auf die HTML-Controller beschränkt und tolerieren
  Datenbankausfälle, damit Health-Probes und APIs unberührt bleiben.
- **Umgesetzt (Teil 3):** Client-API: `GET /api/v1/spaces`,
  `GET /api/v1/spaces/{id}` mit Hauptseiten, `POST /api/v1/spaces/{id}/open`;
  `space` in Seitendetails, Suchtreffern und Verschiebe-Optionen; `space` beim
  Anlegen von Hauptseiten, bei der Suche und beim Verschieben auf die oberste
  Ebene eines anderen Space.
- **Geprüft (Teil 2 und 3):** `SpaceIntegrationTest` zusätzlich mit
  Umschalter, Homepage und Übersicht, Seitenleiste je Space, Anlegen im
  gewählten Space, Suche je Space, Verschieben auf die oberste Ebene eines
  anderen Space und dem Client-API-Ablauf (Liste, Öffnen, Baum, Anlegen,
  Suche, Verschieben, Ausschluss ohne Freigabe); `verify` mit JAR-Smoke-Test
  lokal erfolgreich.
- **Umgesetzt (Teil 4, Feinschliff):** Der Umschalter in der Kopfzeile ist
  ein Chip mit Space-Schlüssel und Namen neben dem Logo; das Menü zeigt je
  Space Schlüssel, Namen, Beschreibung, Häkchen am aktuellen Space und
  Kennzeichen für archivierte Spaces, darunter „All spaces" und „New space",
  alles im Stil der Oberfläche statt der Bootstrap-Vorgaben. Die Favoriten in
  der Seitenleiste und `GET /api/v1/starred?space=` sind je Space gefiltert;
  Favoriten tragen ihren Space. Öffnet eine Seite oder Space-Übersicht per
  htmx einen anderen Space, tauscht die Antwort Umschalter und Kopf der
  Seitenleiste out-of-band und lädt Baum und Favoriten neu; ein vollständiger
  Seitenaufruf zeigt den Space direkt im Layout.
- **Grenzen:** Die mobile App hat den Space-Umschalter seit dem 1. November
  2026 (knowledgeroot-app, PR #1). Die
  Space-Übersicht zeigt bis zu 100 Hauptseiten ohne Blättern. Spaces lassen
  sich archivieren, aber nicht löschen.

### R52 – MCP-Server mit OAuth 2.1 für KI-Assistenten

- [x] Lokal umgesetzt und geprüft am 1. November 2026.
- **Ziel:** KI-Assistenten wie Claude sollen Knowledgeroot wie in eproc-api
  als MCP-Server nutzen: Anmeldung per OAuth mit dem eigenen Konto, Lesen und
  auf Wunsch Schreiben mit den Rechten des Benutzers, abschaltbar durch
  Administratoren.
- **Umgesetzt:** Spring AI 2.0.2 (`spring-ai-starter-mcp-server-webmvc`,
  Streamable HTTP zustandslos auf `/mcp`) und der in Spring Security 7.1
  enthaltene Authorization Server statt des Eigenbaus aus eproc: Authorization
  Code mit PKCE, Refresh-Rotation, dynamische Client-Registrierung (RFC 7591,
  offen, aber nur öffentliche Clients mit Rückkehr-URIs auf freigegebene Hosts
  oder `localhost`), Metadata nach RFC 8414 und RFC 9728, Bearer-401 mit
  `resource_metadata`. Anmeldung über den Formular-Login einschließlich
  zweitem Faktor, eigene Zustimmungsseite `/oauth2/consent` mit Wahl zwischen
  `mcp:read` und `mcp:write`. Access-Tokens als JWT (15 Minuten,
  Benutzer-ID als Subjekt, Zielgruppe `/mcp`, Passwortmarke), Refresh 7 Tage;
  Signaturschlüssel in `oauth2_signing_key`, privat mit `KR_MASTER_KEY`
  verschlüsselt. Changeset `1.0.17-mcp` mit den Tabellen des Authorization
  Servers. Tools `list_spaces`, `search_pages`, `get_page`, `list_pages`,
  `list_starred`, `list_comments` sowie mit Schreibrecht `create_page`,
  `update_page` (Revisionsprüfung) und `add_comment`; jedes Tool läuft durch
  `McpToolSupport` (Scope-Prüfung, Log, feste Fehlertexte statt Ursachen).
  Admin → Settings schaltet den Server und pflegt die Host-Liste; das Profil
  zeigt verbundene Assistenten und trennt sie; stündliches Aufräumen
  abgelaufener Autorisierungen. Passwortwechsel, Deaktivierung und Löschung
  beenden den Zugriff. Beschreibung in [mcp.md](mcp.md) und
  [product-functions.md](product-functions.md#ki-assistenten-über-mcp).
- **Geprüft:** `McpIntegrationTest` gegen echten Port und MariaDB mit dem
  MCP-Java-SDK-Client (Server aus, Einschalten und Host-Validierung, Metadata,
  `WWW-Authenticate`, Registrierung mit Ablehnungen, Ablauf über Login und
  Zustimmung, Leser, Außenstehender, Bearbeiter mit Anlegen, Revisionskonflikt,
  Speichern, Kommentar und Unterseiten, Refresh-Rotation, Profil und Trennen,
  Passwortwechsel, Ausschalten); `McpSettingsTest` für die Rückkehr-Allow-List;
  die bestehende Testsuite unverändert grün.
- **Grenzen:** Löschen, Verschieben, Anhänge und das Audit-Log kamen mit R54
  nach; Rechte bleiben ohne Tool. Die Zustimmung gilt je registriertem Client;
  claude.ai registriert sich je Connector neu. Die mobile App ist nicht
  betroffen.

### R53 – Graphit-Theme statt Schwarz

- [x] Lokal umgesetzt und geprüft am 1. November 2026.
- **Ziel:** Der Dark Mode soll wie moderne IDE-Themes in Graugrün statt
  reinem Schwarz erscheinen, die Kopfzeile im Light Mode nicht mehr schwarz.
- **Umgesetzt:** Nur Farb-Tokens in `layout.css`: Dark Mode mit Inhalt
  `#1e1f22`, Leisten `#2b2d30`, Feldern `#35373b`, Rahmen `#393b40` und
  Text `#dfe1e5`; Light Mode behält den weißen Inhalt und bekommt dieselbe
  Graphit-Kopfzeile wie der Dark Mode, Marke und „New" dort in Lime,
  `Edit`/`Comment` im Inhalt bleiben schwarz; Login-Seite mit Lime-Marke
  im Dark Mode; Vorlade-Hintergrund im neuen Grau. Drei Varianten für den
  Light Mode wurden als Screenshots verglichen (hellgraue Leiste, dunkle
  Kopfzeile, dunkle Kopfzeile plus Seitenleiste); gewählt wurde die dunkle
  Kopfzeile.
- **Geprüft:** Screenshots der Seitenansicht mit Seitenleiste und der
  Login-Seite in beiden Themes gegen die laufende Anwendung.

### R54 – MCP-Server: vollständiger Werkzeugsatz, Resources, Prompts und Audit

- [x] Lokal umgesetzt und geprüft am 1. November 2026.
- **Ziel:** Alle noch fehlenden MCP-Funktionen außer dem Hochladen von
  Anhängen nachreichen, Markdown als Austauschformat, und jeden Aufruf
  revisionssicher protokollieren mit Einsicht für Administratoren.
- **Umgesetzt:** Neue Tools `get_space`, `get_tree`, `recent_changes`,
  `list_labels`, `pages_by_label`, `list_attachments`, `get_attachment`
  (Text, Markdown, CSV, JSON, XML, HTML, PDF über PDFBox 3.0.8),
  `get_history`, `get_revision`, `compare_revisions`, `set_labels`,
  `delete_comment`, `star_page`, `delete_page`, `restore_page`,
  `move_page`, `delete_attachment`; `search_pages` filtert nach Label,
  Änderungsdatum und Bearbeiter (`PageFilter.label`/`newestFirst`,
  `PageLabelDao.listLabels` über die lesbaren Seiten). Inhalte sind
  Markdown (flexmark 0.64.8, HTML mit `format=html`). Resources
  `knowledgeroot://page/{id}` und `knowledgeroot://space/{id}`, Prompts
  `summarize_space`, `find_stale_pages`, `draft_page`. Audit in
  `mcp_audit` (Changeset `1.0.18-mcp-audit`) über `McpToolSupport` für
  Tools, Resources und Prompts mit Client aus dem Token-Claim `cid`,
  Ratenbegrenzung 240 Aufrufe je Benutzer und Minute, Aufräumen nach
  90 Tagen; Admin-Seite `/admin/mcp` mit allen Verbindungen (Trennen) und
  dem Protokoll. Beschreibung in [mcp.md](mcp.md).
- **Geprüft:** `McpFeaturesIntegrationTest` gegen echten Port und MariaDB
  mit dem MCP-Java-SDK-Client (alle neuen Tools, Suchfilter, Resources,
  Prompts, Audit-Zeilen ohne Seiteninhalte, Admin-Seite mit Trennen);
  `McpIntegrationTest` an das Markdown-Standardformat angepasst.
- **Grenzen:** Kein Hochladen von Anhängen; Labelzählung nur über lesbare
  Seiten; Ratenbegrenzung je Instanz im Speicher.

### R55 – Version 1.0.0 freigeben und 1.1.0-rc.1 vorbereiten

- [x] Umgesetzt am 1. November 2026; beide Tags sind veröffentlicht (siehe
  [release.md](release.md)).
- **Ziel:** Die 1.0-Linie als stabile Version 1.0.0 abschließen und die
  1.1-Linie mit R49 bis R54 als ersten Kandidaten veröffentlichen, damit
  Spaces, zweiter Faktor, MCP-Server und Graphit-Theme ausprobiert werden
  können.
- **Umgesetzt:** Auf `release/1.0` POM und beide Dockerfiles auf `1.0.0`,
  R50 (Connector/J 3.5.11) nachgezogen, damit der Abhängigkeitsscan des Tags
  frei bleibt; README, [release.md](release.md) und das Abnahmeprotokoll
  beschreiben die stabile Version. Auf `master` POM und beide Dockerfiles auf
  `1.1.0-rc.1`; README, release.md, Abnahmeprotokoll und die Grenzen von R49,
  R51 und R52 aktualisiert (die mobile App beherrscht Spaces und zweiten
  Faktor, R54 hat die MCP-Lücken geschlossen). Vorher wurden die 14 offenen
  Dependabot-/Snyk-PRs geschlossen, die alle durch neuere Versionen auf
  `master` überholt waren, und 51 verwaiste Branches gelöscht; es bleiben
  `master` und `release/1.0`. Die Homepage knowledgeroot.org nennt 1.0.0 als
  stabile Version, beschreibt die 1.1-Funktionen mit neuen Screenshots und
  zeigt, wie der Kandidat per Docker-Tag `v1.1.0-rc.1` oder JAR ausprobiert
  wird.
- **Geprüft:** `./mvnw verify` auf beiden Branches lokal; PR-Läufe der CI.
- **Grenzen:** Das Abnahmeprotokoll für ein Zielsystem bleibt offen.
  `release/1.0` ist weiterhin nicht per Ruleset geschützt. Der erste
  Tag-Versuch scheiterte an R56.

### R56 – Tag-Läufe scheitern am Fixture-Test der Release-Assets

- [x] Behoben am 1. November 2026.
- **Anlass:** Die ersten Tag-Läufe von `v1.0.0` (41347537762) und
  `v1.1.0-rc.1` (41347538306) brachen im Schritt „Assemble release assets"
  ab, bevor etwas veröffentlicht wurde: Die Unit-Tests von
  `scripts/release-assets.test.mjs` laufen im selben Schritt mit exportiertem
  `RELEASE_TAG`, und `assembleAssets()` fällt ohne übergebenen Tag auf die
  Umgebung zurück. Der Test „untagged builds assemble without a tag check"
  verglich so den echten Tag mit der Fixture-Version `1.0.0-rc.3`; beim
  rc.3-Tag war das zufällig identisch.
- **Umgesetzt:** Die Testdatei löscht `RELEASE_TAG` vor den Tests (#291,
  Backport #292). Weil das Ruleset bestehende `v*`-Tags schützt und keine
  Bypass-Akteure kennt, wurde es für das Löschen der beiden unveröffentlichten
  Tags vorübergehend entfernt; es ist mit denselben Regeln wieder einzurichten
  ([repository-protection.md](repository-protection.md)). Die Tags wurden auf
  die korrigierten Merge-Commits gesetzt.
- **Geprüft:** `RELEASE_TAG=v9.9.9 node --test scripts/release-assets.test.mjs`
  lokal (4 Tests), PR-Läufe und die erfolgreichen Tag-Läufe (siehe
  [release.md](release.md)).
- **Grenzen:** Ein Tag-Lauf, der nach `verify` scheitert, lässt sich wegen des
  Rulesets nur mit neuer Nummer oder vorübergehend deaktiviertem Ruleset
  wiederholen; beides ist jetzt in [release.md](release.md) beschrieben.

### R57 – Sprachen der Oberfläche

- [x] Lokal umgesetzt und geprüft am 3. November 2026.
- **Ziel:** Benutzer wählen ihre Sprache im Profil, Administratoren in der
  Benutzerverwaltung; alle festen Texte der Oberfläche sind übersetzbar,
  beginnend mit den gängigen Sprachen.
- **Umgesetzt:** Spring-`MessageSource` mit `i18n/messages*.properties`
  (Englisch als Basis, Deutsch, Französisch, Spanisch, Italienisch,
  Niederländisch; rund 710 Schlüssel), `UserLocaleResolver` (Profilsprache,
  sonst `Accept-Language`, sonst Englisch, nie die Serversprache), Auswahl
  „Automatisch" oder eine Sprache im Profil und beim Anlegen und Bearbeiten
  von Benutzern, Changeset `1.0.19-user-language` (der nie gewählte
  Platzhalter `en_US` wird zu „Automatisch"). Alle 49 Templates auf
  Schlüssel umgestellt, `html lang` folgt der Sprache, Datumsformate je
  Sprache. Skripttexte (Fehlerbanner, Link kopieren, Upload, Editor-Toolbar,
  Berechtigungen im Editor) über `window.krI18n`/`krT`; die bisher fest
  deutschen Editor- und Berechtigungstexte sind damit im englischen UI
  englisch. Fehlermeldungen der Dienste werden in HTML-Controllern über
  `UiMessages` übersetzt, die Client-API und der MCP-Server bleiben
  englisch. Wiederherstellungs-Mails in der Sprache des Empfängers. Nach
  einem Sprachwechsel im Profil lädt htmx die ganze Seite neu. Ungenutztes
  Template `file/new.html` entfernt. Beschreibung in
  [translations.md](translations.md).
- **Geprüft:** `MessageBundleTest` (gleiche Schlüssel und Parameter in allen
  Sprachen, gültige `MessageFormat`-Muster, alle benutzten Schlüssel
  vorhanden, Rückfalltexte der Skripte, jede feste Begründung übersetzbar),
  `TemplateTextTest` (kein fester Text in Templates), `LanguagesTest`
  (Auswahlreihenfolge, Normalisierung, `Accept-Language`) und
  `I18nWebIntegrationTest` gegen MariaDB (Browsersprache für Gäste,
  Profilwahl mit sofortiger Wirkung und `HX-Redirect`, Ablehnung
  unbekannter Codes, Wahl durch Administratoren, übersetzte Begründung,
  Migration). Der Browser-Smoketest läuft fest mit `en-US`.
- **Grenzen:** Die Übersetzungen sind maschinell erstellt und sollten von
  Muttersprachlern durchgesehen werden. Die Client-API bietet die Sprache noch
  nicht an. `user.timezone` wird weiterhin nicht ausgewertet. Begründungen
  mit variablem Inhalt bleiben englisch.

### R58 – GitHub-Auftritt und Ankündigungskanäle

- [x] Lokal umgesetzt am 5. November 2026.
- **Ziel:** Das Repository soll Besucher aus Listen und Communities überzeugen,
  bevor das Projekt angekündigt wird: Pitch, Screenshots, Featureliste und ein
  Fünf-Minuten-Einstieg statt der bisherigen Sammlung von Dokumentationsverweisen.
- **Umgesetzt:** README neu aufgebaut (Pitch, Badges, vier Screenshots,
  Featureliste, Versionsübersicht 1.0/1.1, Compose-Schnellstart mit
  `deploy/compose.production.yaml`, MCP-Anbindung in drei Schritten,
  Dokumentationstabelle; Build- und Entwicklungsabschnitte gekürzt übernommen).
  Screenshots unter `docs/screenshots/` samt Social-Preview-Bild, aufgenommen
  von einer wegwerfbaren Instanz aus den veröffentlichten `v1.1.0-rc.1`-Images
  mit `scripts/screenshots/seed.sh` (Beispielinhalte über die Client-API) und
  `scripts/screenshots/shoot.mjs` (headless Chromium über `playwright-core`).
  [promotion.md](promotion.md) nennt die Kanäle in Reihenfolge (awesome-selfhosted,
  selfh.st, AlternativeTo, Reddit, Show HN, Fediverse, MCP-Verzeichnisse,
  App-Kataloge, deutschsprachige Verzeichnisse, freshcode.club), die
  `gh`-Befehle für Beschreibung, Homepage und Topics sowie die Texte je Kanal.
- **Geprüft:** Schnellstart der README wörtlich gegen die veröffentlichten
  rc.1-Images ausgeführt (Compose-Start, Bootstrap-Login, Anlegen von Space und
  Seiten über UI und API); `npx eslint scripts/screenshots/shoot.mjs` ohne Befund.
- **Grenzen:** GitHub-Beschreibung, Topics und Social Preview sind noch nicht
  gesetzt (Befehle in promotion.md). Keine Demo-Instanz. Der Editor fehlt in den
  Screenshots, weil das rc.1-Image die Toolbar noch deutsch zeigt (R57 kam
  danach); nach dem 1.1.0-Tag neu aufnehmen. Die Ankündigung selbst soll mit
  dem stabilen 1.1.0 erfolgen.

### R59 – Version 1.1.0 auf release/1.1 freigeben

- [x] Veröffentlicht am 6. November 2026: Tag `v1.1.0` auf dem Merge-Commit
  `7b02c9d` von PR #303, Tag-Lauf 42288713995 mit `verify` und Publish
  bestanden; Digests und JAR-Prüfsumme in [release.md](release.md).
- **Ziel:** Die 1.1-Linie mit Spaces, zweitem Faktor, MCP-Server, Client-API,
  Graphit-Theme und Oberflächensprachen als stabile Version abschließen, damit
  die Ankündigung ([promotion.md](promotion.md)) auf ein Release statt auf einen
  Kandidaten verweist.
- **Umgesetzt:** Wartungsbranch `release/1.1` von `master` (`388e2a7`)
  abgezweigt, darauf POM und beide Dockerfiles auf `1.1.0`; README
  (Versionstabelle, Schnellstart auf `v1.1.0`), [release.md](release.md) und
  das Abnahmeprotokoll beschreiben die stabile Version. Gegenüber `1.1.0-rc.1`
  enthält der Branch R56, R57, R58 und Spring Boot 4.1.2 (#301). Vorher wurde
  PR #296 (Dependabot, Spring Boot 4.1.2) als durch #301 überholt geschlossen;
  die Dependabot-PRs #295 (zxing 3.5.4), #297 (Playwright 1.64.0), #298
  (htmx-spring-boot 6.0.1) und #299 (htmx.org 4.0.0) bleiben offen und sind
  nicht Teil von 1.1.0, die beiden Major-Sprünge brauchen einen eigenen
  Browsertest in der nächsten Linie.
- **Geprüft:** `./mvnw verify` lokal auf `release/1.1.0`; PR-Lauf der CI
  (erst nach R60 grün, der erste Lauf blockierte im Container-Audit); Tag-Lauf
  mit `verify` und Publish.
- **Nachgezogen auf `master`:** POM und beide Dockerfiles auf
  `1.2.0-SNAPSHOT`, README, release.md und Abnahmeprotokoll wie auf
  `release/1.1`; die Screenshots der README neu aus den veröffentlichten
  1.1.0-Images aufgenommen, jetzt mit Editor und Einstellungsseite, und
  `shoot.mjs` legt den zweiten Space selbst an.
- **Grenzen:** Das Abnahmeprotokoll für ein Zielsystem bleibt offen. Die
  Dependabot-PRs #295, #297, #298 und #299 warten auf die 1.2-Linie.

### R60 – apt-Korrektur CVE-2026-109518 in beiden Images

- [x] Lokal umgesetzt und geprüft am 5. November 2026.
- **Anlass:** Der gehostete Scan für den Release-PR #303 blockierte mit
  `CVE-2026-109518` (HIGH, `apt` und `libapt-pkg6.0t64 2.8.3`), Ubuntu-Fix
  `2.8.4ubuntu0.1` vom 4. November. Weder der gepinnte Temurin-Digest noch
  der neuere Tag `25.0.5_8-jre-noble` noch der MariaDB-Digest enthalten ihn.
- **Umgesetzt:** Beide Dockerfiles erhalten wieder eine gezielte Schicht
  `apt-get install --only-upgrade` mit den beiden auf `2.8.4ubuntu0.1`
  gepinnten Paketen, wie vor R38; Digests und Laufzeitversionen bleiben.
  Beschreibung in [image-security.md](image-security.md#apt-korrektur-in-beiden-images-r60).
  Die Änderung wird auf `release/1.1` übernommen, damit 1.1.0 freigegeben
  werden kann.
- **Geprüft:** Beide Images lokal gebaut, `dpkg-query` zeigt
  `apt 2.8.4ubuntu0.1`; `scripts/audit-image.mjs` App **105 Pakete, keine
  blockierenden Funde**, Datenbank **149 Pakete, keine blockierenden Funde**.
  Gehosteter Nachweis mit den PR-Läufen.
- **Grenzen:** Die Schicht ist ein Übergang; bei der nächsten Aktualisierung
  der Basisimages ist zu prüfen, ob die Hersteller-Builds `apt 2.8.4ubuntu0.1`
  enthalten, und sie dann zu entfernen.

## 10. Version 1.2

Stand der Planung: 15. November 2026. Version 1.1.0 ist seit dem 6. November
2026 freigegeben, `master` steht auf `1.2.0-SNAPSHOT`. Die Linie 1.2 bringt
das Bearbeiten in Arbeitskopien mit automatischem Speichern und gemeinsamem
Bearbeiten, die Anmeldung über einen externen Identitätsanbieter, Vorlagen,
Anhänge über API und MCP, Benachrichtigungen und den Volltextindex. Nach R66
wurde am 15. November 2026 entschieden: R68 (Volltextindex) bleibt in 1.2,
R67 (Export/Import) wandert in die Linie 1.3. Am 20. November 2026 kam R69
hinzu: der Export einzelner Seiten als PDF und Word, als fester Teil von
1.2 und als Vorgriff auf R67. Die Reihenfolge folgt den Abhängigkeiten:
R62 ändert das Datenmodell, auf dem R64, R65 und R66 aufsetzen.

Ausgangslage aus den Grenzen der 1.1-Einträge: MCP und Client-API laden
keine Anhänge hoch, MCP hat kein Rechte-Tool (R52/R54); die Client-API
bietet die Sprache nicht an und `user.timezone` bleibt unausgewertet (R57);
Versionen und gelöschte Seiten werden nicht ausgedünnt, Spaces lassen sich
nicht löschen, die Space-Übersicht zeigt höchstens 100 Hauptseiten (R51);
die Mailwarteschlange von R36 ist nicht dauerhaft; die Suche liest ohne
Index.

### R61 – Basisimages: Aktualisierung und Audit außerhalb der Feature-PRs

- [ ] Zurückgestellt; wird nach R62 oder beim nächsten blockierenden
  Basisimage-Befund angegangen.
- **Anlass:** R60 musste einen Befund im Ubuntu-Paket `apt` selbst
  korrigieren, obwohl er den Hersteller der Basisimages betrifft. Der
  Imagescan blockiert jeden PR, sobald ein HIGH-Befund ohne Hersteller-Build
  erscheint, auch wenn der PR nichts an den Images ändert.
- **Ziel:** Dependabot beobachtet die Docker-Basisimages (`docker`-Ökosystem
  für `Dockerfile` und `deploy/Dockerfile.database`) und öffnet eigene PRs
  für neue Digests. Ein wöchentlicher geplanter Audit-Lauf scannt die
  veröffentlichten Images `latest` und das aktuelle Stable, damit neue
  Befunde als Issue sichtbar werden statt erst im nächsten Feature-PR.
  `apt` und `libapt-pkg` werden aus den Laufzeit-Images entfernt, da zur
  Laufzeit keine Pakete installiert werden; damit entfällt die Klasse der
  R60-Befunde. Die Schicht aus R60 entfällt, sobald die Hersteller-Builds
  die Korrektur enthalten.
- **Abnahme:** Dependabot-PR für ein Basisimage erscheint; geplanter Lauf
  erzeugt bei einem künstlich gesetzten Befund ein Issue; beide Images ohne
  `apt` bestehen Start, Neustart und Audit; Beschreibung in
  [image-security.md](image-security.md).

### R62 – Arbeitskopie, Entwürfe und automatisches Speichern

- [x] Lokal umgesetzt und geprüft am 7. November 2026.
- **Ziel:** Jede Seite hat neben der veröffentlichten Version eine
  Arbeitskopie. Der Editor speichert automatisch in die Arbeitskopie; Leser
  sehen weiterhin den veröffentlichten Stand. „Veröffentlichen" übernimmt
  die Arbeitskopie als neue Version in die Historie; „Verwerfen" setzt sie
  auf die veröffentlichte Version zurück. Eine neue Seite kann als Entwurf
  angelegt werden: eine Seite ohne veröffentlichte Version, sichtbar nur für
  Bearbeiter mit Schreibrecht, in Navigation und Suche als Entwurf
  gekennzeichnet.
- **Umgesetzt:** Migration `1.0.20-working-copy` (`page.published`,
  Tabelle `page_draft` mit Name, Inhalt, Labels, Basisrevision, Bearbeiter,
  Zeitpunkt); `PageDraftDao`/`PageDraftImpl`; `PageEditingService` mit
  `saveDraft`, `draft`, `discardDraft` und `publish`, Veröffentlichen aus
  dem Formular und per API verwirft die Arbeitskopie; die Revisionsprüfung
  gilt nur noch beim Veröffentlichen, Autosave erhöht die Revision nicht und
  erzeugt keine Version. Unveröffentlichte Seiten verlangen in
  `PagePermissionImpl` und `ReadablePagesSql` das Bearbeitungsrecht zum
  Lesen, damit Seitenleiste, Suche, Client-API, MCP, Anhänge und Kommentare
  dieselbe Regel anwenden. Oberfläche: Autosave in `frontend/editor.js`
  (zwei Sekunden nach der letzten Änderung, Statuszeile, Pause und Abbruch
  beim Veröffentlichen, `keepalive` beim Verlassen), Hinweis mit
  Zeitpunkt/Bearbeiter, Warnung bei veralteter Arbeitskopie, „Discard
  working copy", „Publish changes"/„Publish", „Save as draft" beim Anlegen,
  Entwurfshinweis und Veröffentlichen in der Seitenansicht, Kennzeichen
  „Draft" in Seitenleiste und Suche. Client-API: `published` und
  `hasWorkingCopy` in den Seitendetails, `GET/PUT/DELETE /pages/{id}/draft`,
  `POST /pages/{id}/publish`, `published: false` beim Anlegen, `draft` in
  Baum und Suche. MCP: `update_page` schreibt in die Arbeitskopie und
  veröffentlicht nur mit `publish=true`, `publish_page`, `create_page` mit
  `draft`, `get_page` nennt `published`/`hasWorkingCopy`. Texte in allen
  sechs Sprachen. Beschreibung in
  [product-functions.md](product-functions.md#arbeitskopie-entwürfe-und-automatisches-speichern),
  [editor.md](editor.md#automatisches-speichern-r62),
  [page-history.md](page-history.md), [client-api.md](client-api.md) und
  [mcp.md](mcp.md).
- **Entscheidungen:** Genau eine Arbeitskopie je Seite, sichtbar für alle
  mit Schreibrecht (Grundlage für R63). Entwürfe erscheinen für Leser ohne
  Schreibrecht nirgends, auch nicht in `/api/v1/tree`. Eine veröffentlichte
  Seite wird nicht wieder zum Entwurf.
- **Geprüft:** `WorkingCopyIntegrationTest` (Autosave ohne Version und
  Revision, Bereinigung, 403/428/409, Editor startet mit der Arbeitskopie,
  Hinweise nur für Bearbeiter, Veröffentlichen aus Formular und per Aktion
  samt Labels, Verwerfen, veraltete Arbeitskopie, Entwurfsseite für Leser,
  Gäste, Baum und Suche unsichtbar und für Bearbeiter gekennzeichnet,
  Veröffentlichen des Entwurfs, Client-API-Ablauf); `McpIntegrationTest`
  und `McpFeaturesIntegrationTest` an die neue Semantik angepasst
  (Arbeitskopie, `publish_page`, Entwurf unsichtbar für Leser);
  `PageAccessWebTest` und `PagePermissionDatabaseTest` um die neue
  Abhängigkeit ergänzt; `InstallationTest` erwartet die neue Spalte beim
  Legacy-Upgrade. Vollständiges `verify` lokal: **BUILD SUCCESS, 388 Tests
  und der Chromium-Smoke-Test erfolgreich, keine Fehler oder übersprungenen
  Tests**; gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Gleichzeitiges Bearbeiten derselben Arbeitskopie folgt bis
  R63 der Regel „letztes Autosave gewinnt". Ein genau beim Veröffentlichen
  laufendes Autosave kann die Arbeitskopie erneut anlegen; sie ist dann als
  veraltet markiert und lässt sich verwerfen. Versionen werden weiterhin
  nicht ausgedünnt.
- **Nachtrag (21. November 2026, R63):** Die mobile App nimmt seit ihrer
  Version 1.2 am gemeinsamen Bearbeiten teil: ihr Editor-Bundle bindet
  Tiptap Collaboration mit demselben Yjs an, der Socket zu
  `/ui/page/{id}/collab` wird von der App mit Sitzungscookie und der
  Herkunft des Servers geöffnet (der Handshake bleibt unverändert), die
  Frames laufen über die WebView-Brücke. Geprüft gegen einen lokalen
  1.2-Server mit einem zweiten Teilnehmer: Seed aus der App, Replay,
  Updates in beide Richtungen, Cursor-Chips, geteilter Titel,
  Published-Frame beim Veröffentlichen aus der App, 4409 nach Verwerfen
  der Arbeitskopie mit „Editor neu laden“.
- **Nachtrag (21. November 2026):** Die mobile App (knowledgeroot-app)
  bearbeitet seit ihrer Version 1.2 in der Arbeitskopie der Client-API:
  Autosave zwei Sekunden nach der letzten Änderung, Veröffentlichen aus
  Editor und Seitenansicht, Entwürfe, Hinweis auf vorhandene und veraltete
  Arbeitskopien; gegen einen 1.1-Server fällt sie auf `PUT /pages/{id}`
  zurück. Ebenso in der App seit 1.2: Vorlagen (R65), Single Sign-on (R64,
  über `capabilities.singleSignOn`), Beobachten und Benachrichtigungen
  (R66), Anhangstreffer (R68) und der Export (R69).

### R63 – Gemeinsames Bearbeiten in Echtzeit

- [x] Lokal umgesetzt und geprüft am 7. November 2026.
- **Ziel:** Mehrere Benutzer bearbeiten dieselbe Seite gleichzeitig und
  sehen Cursor, Auswahl und Namen der anderen. Alle arbeiten auf derselben
  Arbeitskopie aus R62.
- **Umgesetzt:** Tiptap Collaboration und Collaboration-Caret mit Yjs im
  Frontend-Bundle (`@tiptap/extension-collaboration`,
  `@tiptap/extension-collaboration-caret`, `@tiptap/y-tiptap`, `yjs`,
  `y-protocols`, alle MIT, Lizenztexte in `THIRD-PARTY.txt`). Kein
  Node-Dienst: `spring-boot-starter-websocket`, `CollaborationHandler`
  mit einem Raum je Seite unter `/ui/page/{id}/collab`, Replay des
  gespeicherten Logs beim Beitritt, Weiterreichen von Updates und
  Awareness, Seed-Zuweisung an den ersten Browser einer leeren
  Arbeitskopie, Snapshot-Anforderung ab einem Megabyte, Rechteprüfung alle
  30 Sekunden (Schließen mit 4403), Schließen mit 4409, wenn die
  Arbeitskopie verworfen oder die Seite außerhalb des gemeinsamen Dokuments
  geändert wird (Ereignis `WorkingCopyCleared` aus `PageEditingService`).
  Veröffentlichen aus einem Live-Editor (Formularfeld `live=true`) oder
  von der Seitenansicht behält das Log und den Raum: Ereignis
  `WorkingCopyPublished`, Frame „Published" mit neuer Revision und Login,
  die anderen Browser bearbeiten weiter und veröffentlichen ohne Konflikt;
  ein Live-Autosave mit veralteter Revision wird mit 409 beantwortet und
  wiederholt. `CollaborationHandshake`
  verlangt die eigene Herkunft und das Bearbeitungsrecht; die Sitzung kommt
  aus dem Cookie. Migration `1.0.21-live-collaboration` mit Tabelle
  `page_collab_update`, die mit der Arbeitskopie gelöscht wird;
  `PageCollabStore` mit Anhängen, Verdichten und Löschen. Im Browser
  `LiveProvider` (eigener Transport, Wiederverbindung bis fünf Mal,
  Fallback auf den Einzelmodus nach acht Sekunden), Editor erst nach dem
  Abgleich, Statusleiste unter der Überschrift mit grünem Punkt, einem
  Chip je Mitbearbeiter (Initiale in Cursorfarbe) und dem Stand des
  automatischen Speicherns, Hinweisbox mit „Reload editor" bei 4409,
  schreibgeschützter Editor nach 4403/4409, Autosave nur für eigene
  Transaktionen. Fehlermeldungen von htmx-Anfragen als schließbare
  Hinweisbox im Stil der Anwendung statt des Bootstrap-Balkens.
  nginx-Beispiel mit WebSocket-Upgrade, Beschreibung
  in [product-functions.md](product-functions.md#gemeinsames-bearbeiten-in-echtzeit),
  [editor.md](editor.md#gemeinsames-bearbeiten-r63) und
  [production.md](production.md#live-bearbeiten-hinter-dem-proxy). Texte
  in allen sechs Sprachen.
- **Geprüft:** `LiveCollaborationIntegrationTest` gegen einen echten Port
  (Leser, fremde Herkunft, fehlende Herkunft und unbekannte Seite
  abgewiesen; Seed-Flag, Replay in Reihenfolge, Weiterreichen mit Id ohne
  Echo, Awareness ohne Speicherung, Verdichtung mit Erhalt späterer
  Updates, Published-Frame mit Revision und Login an beide Browser beim
  Veröffentlichen aus dem Live-Editor und von der Seitenansicht bei
  erhaltenem Log, 409 für ein Live-Autosave mit alter Revision, Schließen
  mit 4409 samt leerem Log bei Inhalt von außerhalb, Übergang der
  Seed-Rolle, Schließen mit 4403 nach Rechteentzug); `ApplicationSmokeIT`
  mit zwei Chromium-Tabs: zweiter Tab sieht den Text des ersten, den
  Cursor mit Namen und den Teilnehmer-Chip, Tippen in beiden ergibt
  denselben Inhalt, Veröffentlichen im zweiten lässt den ersten
  weiterarbeiten, dessen eigenes Veröffentlichen danach ohne 409 gelingt
  und beide Ergänzungen enthält. OSV-Scan mit
  den neuen npm-Paketen: **352 Paketversionen, keine Treffer**.
  Vollständiges `verify` lokal: **BUILD SUCCESS, 391 Tests und der
  Chromium-Smoke-Test erfolgreich, keine Fehler oder übersprungenen Tests**;
  gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Live-Sitzungen liegen im Speicher einer Instanz; mehrere
  Instanzen brauchen Sitzungsbindung. Die Rechteprüfung läuft im 30-Sekunden-Takt, ein Entzug
  wirkt also mit Verzögerung. Awareness ist nicht persistent: Wer beitritt,
  sieht Cursor erst, wenn die anderen sich erneut melden (die Anwendung
  fordert das beim Beitritt an). Keine Lastmessung mit vielen Sockets je
  Seite. Eingaben während einer unterbrochenen Verbindung werden beim
  Wiederverbinden nicht nachgesendet; der Browser speichert sie nur in
  seiner Arbeitskopie.
- **Nachtrag (8. November 2026):** Nach dem ersten Ausprobieren
  überarbeitet: Veröffentlichen beendet die Live-Sitzung der anderen nicht
  mehr (vorher bekamen sie 4409 und beim eigenen Veröffentlichen 409),
  Statusleiste mit Namen der Mitbearbeiter, Hinweisboxen statt grauer
  Textzeilen und des Bootstrap-Fehlerbalkens. Name und Labels sind Teil des
  gemeinsamen Dokuments (Y.Map `fields`), damit ein Veröffentlichen aus
  einem anderen Browser keine fremde Titel- oder Label-Änderung
  überschreibt; der Smoke-Test prüft das mit Labels aus dem zweiten Tab. Vollständiges `verify` lokal
  danach erneut: **BUILD SUCCESS, 391 Tests und der Chromium-Smoke-Test**
  **mit dem neuen Ablauf erfolgreich**.

### R64 – Anmeldung über OpenID Connect

- [x] Lokal umgesetzt und geprüft am 8. November 2026.
- **Ziel:** Benutzer melden sich wahlweise über einen externen
  Identitätsanbieter an (OIDC: Keycloak, Authentik, Entra ID, Google).
  Konten werden beim ersten Login angelegt oder über die Mailadresse mit
  bestehenden Konten verknüpft; Gruppen können aus Claims übernommen
  werden.
- **Umgesetzt:** `spring-boot-starter-oauth2-client`; Konfiguration über
  `KR_OIDC_ISSUER`, `KR_OIDC_CLIENT_ID`, `KR_OIDC_CLIENT_SECRET` (leer =
  öffentlicher Client mit PKCE), `KR_OIDC_SCOPES`, `KR_OIDC_NAME`,
  `KR_OIDC_GROUPS_CLAIM`, `KR_OIDC_ADMIN_GROUP`, `KR_OIDC_CREATE_GROUPS`
  (`OidcSettings`, Prüfung beim Start). `OidcClientRegistrations` baut die
  Registrierung beim ersten Klick aus dem Discovery-Dokument, damit ein
  nicht erreichbarer Anbieter den Start nicht verhindert; `/login/oidc`
  prüft den Anbieter und leitet in den Spring-Ablauf. `OidcAccountService`
  verknüpft Issuer und `sub` (Tabelle `user_identity`, Migration
  `1.0.22-oidc-login`) mit einem Konto: genau ein Konto mit verifizierter
  Mailadresse wird verknüpft, sonst entsteht ein Konto mit Login aus
  `preferred_username`, zufälligem Passwort und ausgeschalteter lokaler
  Anmeldung (`user.local_login`); unverifizierte oder mehrdeutige
  Mailadressen werden abgelehnt. Gruppen aus dem Claim werden bei jeder
  Anmeldung hergestellt und zuvor übernommene wieder entzogen, das
  Admin-Kennzeichen folgt der Admin-Gruppe. `OidcLoginSuccessHandler` legt
  denselben `KnowledgerootUserToken` wie der Passwort-Login in die Sitzung
  und geht über `/login/success` weiter (damit auch der MCP-OAuth-Ablauf);
  `OidcLoginFailureHandler` protokolliert Fehlercode und -beschreibung und
  zeigt auf der Anmeldeseite einen neutralen Hinweis. Anmeldeseite mit Knopf
  „Sign in with …“, Benutzerformular mit Schalter „Allow sign-in with the
  local password“ und Anzeige der verknüpften Identität, Benutzerliste mit
  „SSO“; `DatabaseAuthentificationProvider` lehnt Passwort-Logins für
  Konten ohne lokale Anmeldung ab (Formular und Client-API). Beschreibung
  in [authentication.md](authentication.md#anmeldung-über-openid-connect-r64)
  mit Keycloak-Beispiel, `deploy/production.env.example`, README,
  [client-api.md](client-api.md). Texte in allen sechs Sprachen.
- **Geprüft:** `OidcLoginIntegrationTest` gegen den eingebetteten Anbieter
  `FakeOidcProvider` (Discovery, Authorization Code mit PKCE, RS256-ID-Token
  mit Nonce, JWKS, Userinfo): Erstanmeldung legt Konto mit Name, Mail,
  Sprache, Gruppen (bestehende beigetreten, fehlende angelegt) und
  Admin-Kennzeichen an, zweite Anmeldung entzieht Admin und Gruppe wieder;
  verifizierte Mailadresse verknüpft ein bestehendes Konto, das seine
  Passwortanmeldung behält, unverifizierte wird abgelehnt und legt nichts an;
  gesperrte lokale Anmeldung über Formular und Client-API, Umschalten durch
  den Administrator in beide Richtungen. `ApplicationSmokeIT` meldet sich im
  Chromium über den Knopf beim eingebetteten Anbieter an, prüft das neue
  Konto und die zweite Anmeldung in dasselbe Konto. Vollständiges `verify`
  lokal: **BUILD SUCCESS, 394 Tests und der Chromium-Smoke-Test erfolgreich,
  keine Fehler oder übersprungenen Tests**; gehosteter Nachweis mit dem
  PR-Lauf.
- **Grenzen:** Ein Anbieter je Installation; mehrere Anbieter brauchen
  Spring-Security-Konfiguration von Hand. Kein RP-initiated Logout beim
  Anbieter und keine Übernahme von Profiländerungen nach der ersten
  Anmeldung (Name, Mail bleiben lokal änderbar). Die Client-API kennt
  nur den Passwort-Login; SSO-Konten brauchen für reine API-Clients ein
  vom Administrator freigeschaltetes lokales Passwort. Gruppen werden nur
  aus einem flachen Claim übernommen (Keycloak-Pfade auf das letzte
  Segment gekürzt).
- **Nachtrag (21. November 2026):** `GET /api/v1/session` nennt in
  `capabilities.singleSignOn` den Namen des Anbieters, damit die mobile
  App den Knopf „Anmelden mit …“ anbietet; sie öffnet `/login/oidc` in
  einer eingebetteten Browseransicht und übernimmt danach das
  Sitzungscookie (umgesetzt im App-Repository). Geprüft in
  `OidcLoginIntegrationTest` und `ClientApiIntegrationTest`.

### R65 – Seitenvorlagen und Anhänge über API und MCP

- [x] Lokal umgesetzt und geprüft am 15. November 2026.
- **Ziel:** Berechtigte legen je Space Vorlagen an (Titel, Inhalt, Labels);
  „Neue Seite" bietet sie an. Client-API und MCP können Anhänge hochladen
  und auflisten; MCP erhält ein Prompt je Vorlage.
- **Umgesetzt:** Vorlagen als eigene Tabelle `page_template` je Space
  (Migration `1.0.23-page-templates`; Name je Space eindeutig, bis zu 100
  je Space, Inhalt bereinigt wie Seiten, Labels wie in der Arbeitskopie)
  statt als Seiten mit Vorlagenstatus – so bleiben sie aus Baum, Suche,
  Verlauf, Rechten und MCP-Seitentools heraus. `PageTemplateService`
  (Verwalten nur mit Admin-Level am Space, Lesen mit View-Level,
  `templateFor` lehnt Vorlagen fremder Spaces ab) und
  `PageTemplateRepository`. Oberfläche: Abschnitt „Page templates" in den
  Space-Einstellungen mit Formular (`space/template.html`, derselbe
  Editor), „Neue Seite" mit Auswahl, die das Formular per htmx mit
  Vorlageninhalt neu lädt und einen eingegebenen Namen behält. Client-API:
  `GET /api/v1/spaces/{id}/templates`, `template` in `POST /api/v1/pages`;
  der Multipart-Upload `POST /api/v1/pages/{id}/files` bestand bereits seit
  R57. MCP: `list_templates`, `create_page(template?)` (`content` nur noch
  ohne Vorlage Pflicht), `upload_attachment` (Text oder Base64,
  `UploadPolicy` und `FileUploadService` wie im Browser, Medientyp aus der
  Endung) und ein Prompt `template_<id>` je Vorlage, den
  `McpTemplatePrompts` beim Start und nach `PageTemplatesChanged` am
  zustandslosen Server registriert. Beschreibung in
  [product-functions.md](product-functions.md#seitenvorlagen),
  [editor.md](editor.md#seitenvorlagen-r65), [client-api.md](client-api.md)
  und [mcp.md](mcp.md); README. Texte in allen sechs Sprachen.
- **Geprüft:** `PageTemplateIntegrationTest`: Verwaltung durch
  Space-Verwalter (Edit-Level abgelehnt, Validierung im Formular,
  Duplikat, Bereinigung, Bearbeiten, Vorlage eines fremden Space), „Neue
  Seite" mit Auswahl, Vorbelegung und erhaltenem Namen für Haupt- und
  Unterseiten, Löschen; Client-API mit Liste, Rechten und Anlegen aus
  Vorlage mit und ohne eigene Angaben. `McpFeaturesIntegrationTest`
  erweitert um Upload (Text, Base64, Fehlerfälle, fremde Seite),
  `list_templates`, `create_page` mit Vorlage, Prompt je Vorlage samt
  Audit und Entfernen. `ApplicationSmokeIT` legt im Chromium eine Vorlage an,
  wählt sie bei „Neue Seite", prüft Editorinhalt, erhaltenen Namen und
  Labels der Seite. Vollständiges `verify` lokal: **BUILD SUCCESS, 396
  Tests und der Chromium-Smoke-Test erfolgreich, keine Fehler oder
  übersprungenen Tests**; gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Vorlagen werden nur in der Oberfläche verwaltet (nicht über
  Client-API oder MCP). Eine spätere Änderung der Vorlage wirkt nicht auf
  bereits angelegte Seiten. Die Prompt-Liste ist für alle Assistenten gleich
  und nennt damit Vorlagennamen aller Spaces; der Abruf prüft das Leserecht.
  Der zustandslose MCP-Server meldet neue Prompts nicht aktiv, Clients sehen
  sie beim nächsten Abruf der Liste. Base64-Uploads sind durch die
  Parametergröße des Clients begrenzt; große Dateien bleiben Browser und
  Client-API vorbehalten.

### R66 – Seiten beobachten und Benachrichtigungen

- [x] Lokal umgesetzt und geprüft am 15. November 2026.
- **Ziel:** Benutzer beobachten Seiten oder Spaces und erhalten bei
  Veröffentlichung, Kommentar oder Verschieben eine Mail; Erwähnungen in
  Kommentaren benachrichtigen die genannte Person. Ein Verlauf in der
  Oberfläche zeigt die eigenen Benachrichtigungen.
- **Umgesetzt:** Migration `1.0.24-notifications` mit `page_watch`,
  `space_watch`, `notification_setting`, `notification` und
  `mail_queue`. Ereignisse `PagePublished` (Bearbeiten, Veröffentlichen,
  Anlegen einer veröffentlichten Seite), `PageCommented` (über den neuen
  `PageCommentService`, den Oberfläche, Client-API und MCP nutzen) und
  `PageMoved`; `NotificationService` ermittelt nach dem Commit die
  Beobachter der Seite und ihres Space ohne den Auslöser, prüft das
  Leserecht, schreibt den Verlauf und reiht je nach Einstellung sofort eine
  Mail ein oder sammelt für die stündliche/tägliche Zusammenfassung
  (`sendDigests`, alle fünf Minuten geprüft); Erwähnungen `@login` in
  Kommentaren gehen an aktive Konten mit Leserecht. `MailQueue`: Zeilen in
  der Datenbank, ein Arbeitsthread je Instanz, Wiederholung mit wachsendem
  Abstand, nach acht Versuchen „failed“; Admin → Mail mit Zählern, Liste,
  erneut anstoßen und löschen; gesendete Mails 30 Tage, Verlauf 90 Tage.
  Oberfläche: „Watch“ im Seitenkopf, „Watch space“ in der Space-Übersicht,
  Glocke mit Zähler ungelesener Einträge, Seite „Notifications“ mit Verlauf
  und beobachteten Seiten/Spaces, Abschnitt im Profil für Häufigkeit und
  Erwähnungen. Client-API: `PUT/DELETE /pages/{id}/watch`,
  `PUT/DELETE /spaces/{id}/watch`, `GET /notifications`,
  `POST /notifications/read`, `GET/PUT /profile/notifications`;
  `watched` in Seiten- und Space-Antworten. Konfiguration
  `KR_NOTIFICATIONS_ENABLED` mit `KR_PUBLIC_URL`, `KR_MAIL_FROM` und
  SMTP. Beschreibung in [product-functions.md](product-functions.md#seiten-beobachten-und-benachrichtigungen),
  [monitoring.md](monitoring.md#mailwarteschlange),
  [client-api.md](client-api.md), [account-recovery.md](account-recovery.md),
  README und `production.env.example`. Mail- und Oberflächentexte in allen
  sechs Sprachen.
- **Abweichung:** Die flüchtige Warteschlange aus R36 bleibt für die Mails
  des Passwortresets bestehen, weil dort ein unzustellbarer Link sofort
  widerrufen werden muss; eine Wiederholung aus der Datenbank würde diese
  Zusicherung aufheben. Die neue Warteschlange trägt alle
  Benachrichtigungsmails.
- **Geprüft:** `NotificationIntegrationTest`: Beobachten mit Leserecht
  (403 ohne, Umleitung für Gäste), Veröffentlichung an Seiten- und
  Space-Beobachter ohne den Autor mit Link und Absender, Erwähnung gegen
  Kommentar, neue Seite und Verschieben auf die oberste Ebene für den
  Space-Beobachter, Glocke und Verlauf, Client-API mit `unread` und
  `watched`, Rechteentzug und Beenden der Beobachtung; tägliche
  Zusammenfassung mit Intervall, „never“ nur Verlauf, Erwähnungen aus;
  Warteschlange mit Fehlversuch, Wartezeit, Admin-Seite, erneutem Anstoß,
  Löschen und Endzustand „failed“. Slice-Tests an die neuen Konstruktoren
  angepasst; `ApplicationSmokeIT` öffnet Admin → Mail im Produktionsprofil.
  Vollständiges `verify` lokal: **BUILD SUCCESS, 399 Tests und der
  Chromium-Smoke-Test erfolgreich, keine Fehler oder übersprungenen Tests**;
  gehosteter Nachweis mit dem PR-Lauf.
- **Grenzen:** Wer eine Seite beobachtet, erfährt nichts über ihre
  Unterseiten (dafür den Space beobachten). Kommentare werden nicht
  gelöscht-benachrichtigt, Löschen und Wiederherstellen von Seiten lösen
  keine Benachrichtigung aus. Ein Arbeitsthread je Instanz ohne Sperre: bei
  mehreren Instanzen kann eine Mail doppelt gesendet werden. Keine
  Erwähnungsvervollständigung im Kommentarfeld, `user.timezone` bleibt
  unausgewertet. MCP kennt Beobachtungen
  und Verlauf nicht.

### R67 – Export und Import

- [x] Lokal umgesetzt und geprüft am 13. Dezember 2026 (Linie 1.3; verschoben am 15. November 2026).
- **Ziel:** Einzelne Seiten und ganze Spaces lassen sich als HTML-Archiv
  mit Anhängen und als Markdown exportieren, einzelne Seiten als PDF; ein
  HTML-/Markdown-Import legt Seitenbäume mit Anhängen an.
- **Umsetzung:** Export als ZIP mit stabiler Struktur, der auch als
  Sicherung der Inhalte dient; PDF serverseitig ohne Browser-Abhängigkeit
  (Prüfung der nativen Abhängigkeiten im Image, siehe R17); Import über
  die Oberfläche und die Client-API mit Rechteprüfung am Zielort.
- **Abnahme:** Export/Import-Roundtrip mit Rechten, Labels und Anhängen;
  Imagescan nach Aufnahme neuer nativer Pakete.
- **Entscheidungen (13. Dezember 2026):** ein PR für Export und Import;
  Seitenrechte nur, wenn ein Administrator exportiert und importiert,
  über Login- und Gruppennamen; Kommentare und Versionsverlauf gehören
  nicht dazu. PDF je Seite gibt es seit R69; neue native Pakete sind
  nicht nötig.
- **Umgesetzt:** Paket `transfer`. `TreeExportService` liest alle
  lesbaren Seiten des Space in einer Abfrage
  (`PageDao.listReadablePagesOfSpace`, gleiche Rechte-CTE wie Seitenbaum
  und Suche), nimmt nur Seiten mit lesbarer Vorfahrenkette und schreibt
  das ZIP direkt in die Antwort: `knowledgeroot-export.json`
  (`TransferManifest`, Format `knowledgeroot-export`, Version 1, Seiten in
  Baumreihenfolge mit Labels, Autoren, Anhängen und SHA-256, Rechte nur
  für Administratoren), `index.html`, je Seite `pages/{id}/page.html` und
  `page.md` und die Anhänge unter `pages/{id}/files/`. `TransferLinks`
  macht Links auf exportierte Seiten und Anhänge relativ und beim Import
  wieder absolut mit den neuen IDs. `TreeImportService` nimmt die Datei
  als Request-Body (keine Multipart-Grenzen, eigene Grenze 500 MB),
  prüft das Bearbeitungsrecht am Ziel, weist Pfade außerhalb des Archivs
  (Zip Slip), fremde Formate, fehlende Teile und zu große Einträge vor
  der ersten Seite ab und legt alles in einer Transaktion an:
  `PageCreationService.create(…, announce=false)` ohne Benachrichtigung,
  Anhänge über `FileUploadService` (liefert jetzt die neuen IDs;
  `BytesUpload` liegt dafür in `file.domain`), Rechte über
  `setInheriting` und neue Grants, Inhalt nach dem Umbiegen der Links
  bereinigt und ohne Verlaufseintrag. Einzelne `.md`- und `.html`-Dateien
  werden zu einer Seite. Oberfläche: „Mit Unterseiten (ZIP)“ und „Unter
  dieser Seite importieren“ im Drei-Punkte-Menü, „Exportieren“ und
  „Importieren“ in der Space-Übersicht, Import-Seite mit
  `transfer-import.js`; Hinweise als Codes, übersetzt in sechs Sprachen.
  Client-API `GET /spaces/{id}/export`, `GET /pages/{id}/export-tree`,
  `POST /import`. Grenzen `KR_TRANSFER_MAX_PAGES`,
  `KR_TRANSFER_MAX_IMPORT_SIZE`, `KR_TRANSFER_MAX_ENTRIES`. Doku:
  product-functions.md, client-api.md, storage.md.
- **Geprüft:** `TransferIntegrationTest`: Roundtrip eines Baums mit
  Label, Anhang, Links zwischen Seiten und auf eine Seite außerhalb sowie
  Rechten für Benutzer und Gruppe (Baumreihenfolge, relative Links,
  Manifest, neue IDs in den Links, gleiche Anhangsbytes, Rechte über Namen,
  kein Verlaufseintrag); Leser exportieren nur Lesbares und ohne Rechte,
  Außenstehende 403; Import ohne Bearbeitungsrecht 403, Zip Slip, fremdes
  Archiv, kaputtes ZIP, falscher Dateityp und fehlender Anhang 400 ohne
  angelegte Seite, Rechte für Nicht-Administratoren übersprungen;
  Markdown- und HTML-Datei als Seite (Skripte entfernt); Space-Export und
  Client-API. `ApplicationSmokeIT` importiert eine Markdown-Datei über die
  Import-Seite im Browser.
- **Grenzen:** Kommentare, Versionsverlauf und Beobachtungen werden nicht
  exportiert; ein Import legt immer neue Seiten an und überschreibt nichts.
  Importierte Seiten benachrichtigen keine Beobachter. Der Export lädt bis
  zu 5000 Seiten nacheinander; sehr große Spaces exportiert man in
  Teilbäumen. Links auf Anhänge außerhalb des Exports bleiben unverändert
  und zeigen am Zielort ins Leere.

### R68 – Volltextindex

- [x] Lokal umgesetzt und geprüft am 15. November 2026.
- **Ziel:** Suche über einen Index statt Teilzeichenfolgensuche, mit
  Gewichtung von Titel, Labels und Inhalt und mit Treffern in Anhängen.
- **Umgesetzt:** InnoDB-FULLTEXT-Indizes direkt auf `page(name)`,
  `page(name, content)` und `tag(name)` (Migration `1.0.25-search-index`)
  statt einer eigenen Indextabelle: sie folgen jedem Schreibzugriff von
  selbst, auch Importen per SQL wie im Lasttest, und brauchen keinen
  Nachlauf bei Veröffentlichung. Anhangstexte in `file_text`
  (`AttachmentText` für Text, Markdown, CSV, JSON, XML, HTML und PDF;
  `AttachmentIndex` schreibt beim Hochladen in derselben Transaktion und holt
  Bestände beim Start und jede Minute in Fünfzigerpaketen nach, Binärdateien
  bekommen eine leere Zeile). `SearchTerms` baut die Boolean-Mode-Abfrage
  (`+wort*` je Wort ab drei Zeichen, bis zehn Wörter), `PageImpl` sortiert
  in festen Stufen Titel, Label, Inhalt, Anhang (jüngste Änderung zuerst;
  InnoDB-Relevanzwerte schwanken nach Massenimporten zwischen Zeilen und
  machten die Reihenfolge im CI instabil) und fällt ohne Treffer auf
  die Teilzeichenfolgensuche zurück; die Rechte-CTE bleibt dieselbe.
  Treffer nur im Anhang nennen die Datei (`Page.searchAttachment`) und
  zeigen den Auszug aus ihrem Text, in Oberfläche (`search.in-attachment`),
  Client-API und MCP (`attachment`). Beschreibung in
  [search-and-validation.md](search-and-validation.md#seitenlisten-und-suche),
  [product-functions.md](product-functions.md#suche),
  [load-testing.md](load-testing.md#volltextindex-r68), client-api.md, mcp.md,
  README.
- **Geprüft:** `SearchIndexIntegrationTest`: Stufen Titel, Label, Inhalt,
  Anhang auf vier Seiten mit einem eindeutigen Begriff; Wortanfänge in
  beliebiger Reihenfolge; Anhangstreffer mit Dateiname und Auszug in API und
  Oberfläche; Außenstehender und Gast ohne Treffer; zwei Buchstaben und
  Wortteile über den Rückfall; Umbenennen und Anhang löschen nehmen die
  Treffer heraus; Nachholen des Anhangsindex einmalig, Binärdateien bleiben
  liegen. Bestehende Such-Tests (Oberfläche, Client-API, MCP, Lasttest)
  unverändert bestanden; `PagePermissionDatabaseTest` erwartet im Fenster
  über 5000 Seiten jetzt die jüngste Seite zuerst. Vollständiges `verify`
  lokal: **BUILD SUCCESS, 401 Tests und der Chromium-Smoke-Test erfolgreich,
  keine Fehler oder übersprungenen Tests**. Gehostet geprüft:
  [GitHub-Lauf 43731712680](https://github.com/lordlamer/jknowledgeroot/actions/runs/43731712680)
  für `9b8c530`, Verify erfolgreich. Lastmessung mit 1000 Seiten, 80
  Requests, Parallelität 1/4 (Runner-Messwerte): Gesamt-p95 **95,33/202,17 ms**,
  vor R68 im Lauf 43721188229 94,22/170,07 ms; Suche mit 1000 Treffern
  (`guest-search`) p95 123,22/202,17 ms gegenüber 105,79/132,70 ms, Suche als
  Gruppenmitglied 96,59/214,77 ms gegenüber 94,22/160,76 ms, erfolglose Suche
  mit Rückfall 35,07/67,52 ms gegenüber 38,91/48,45 ms. Die erste Fassung mit
  korrelierten Unterabfragen je Treffer lag bei 138,25/291,87 ms (Lauf
  43729675618) und wurde vor dem Merge durch einmalig materialisierte
  Treffermengen ersetzt; lokal 46 ms für eine Suche über 5000 Seiten wie
  vor R68.
- **Grenzen:** Wörter unter drei Zeichen, Stoppwörter und Wortteile finden
  nur den Rückfall (Teilzeichenfolgen, ungewichtet, seit dem 21. November
  2026 wie der Index jüngste Änderung zuerst statt aufsteigend nach Id,
  nachdem `PagePermissionDatabaseTest` im CI einmal in den Rückfall lief
  und die Reihenfolge kippte). HTML-Tags im Inhalt
  werden mittokenisiert. Keine Zerlegung für CJK-Schriften, keine
  Synonyme oder Stammformen. Die Blätterung bleibt beim Rückfall nicht
  stabil, wenn der Index auf einer späteren Seite leer ausgeht. Kein Lucene;
  die Qualität reicht für die Zielgröße, die Entscheidung bleibt
  dokumentiert.

### R69 – Seitenexport als PDF, Word und Markdown

- [x] Lokal umgesetzt und geprüft am 21. November 2026 (aufgenommen am 20. November 2026).
- **Ziel:** Eine einzelne Seite lässt sich aus der Oberfläche und über die
  Client-API als PDF und als Word-Dokument (`.docx`, auch von LibreOffice
  Writer geöffnet) herunterladen: Titel, Space, Pfad, letzte Änderung,
  der Inhalt mit Überschriften, Listen, Tabellen, Code, Links und den
  eingebetteten Bildern aus den Anhängen. Kommentare und Unterseiten
  gehören nicht dazu; Space- und Baumexport bleiben in R67.
- **Umgesetzt:** Paket `page/export`. `PageExportService` prüft das
  Leserecht, sammelt Titel, Space, Pfad (nur sichtbare Vorfahren), Labels,
  Autoren und den Inhalt (bei nie veröffentlichten Seiten für Bearbeiter die
  Arbeitskopie, wie die Seitenansicht) und löst Bilder über `ExportImages`
  auf: nur Anhänge dieser Installation (`/ui/file/…/download/…`,
  `/api/v1/files/…/content`), nur mit Leserecht auf deren Seite, nur PNG,
  JPEG, GIF und BMP bis 10 MB, höchstens 50 je Export; externe Adressen
  werden nie geladen. `PdfWriter` rendert XHTML mit eigenem Stylesheet über
  OpenHTMLtoPDF 1.1.37 auf PDFBox 3.0.8 (A4, Seitenzahlen, eingebettete
  Liberation-Schriften aus `src/main/resources/fonts`, Bilder als
  Data-URIs). `DocxWriter` bildet das HTML mit Apache POI 5.5.1 ab:
  Formatvorlagen Title und Heading 1 bis 4, Aufzählungen und neu startende
  Nummerierungen bis drei Ebenen, Tabellen mit Kopfzeile, Codeblöcke mit
  Hintergrund, Zitate mit Randlinie, Hyperlinks, Ausrichtung, Textfarbe,
  eingebettete Bilder (auf 600 px Breite skaliert). `MarkdownWriter` nutzt
  den HTML-nach-Markdown-Konverter von MCP (Trennstrich jetzt `---`).
  Oberfläche: Drei-Punkte-Menü der Seitenansicht, Abschnitt „Exportieren
  als" mit PDF, Word und Markdown (`/ui/page/{id}/export?format=`); das
  Menü ist jetzt für alle Betrachter sichtbar, die Bearbeitungseinträge
  bleiben Bearbeitern vorbehalten. Client-API
  `GET /api/v1/pages/{id}/export?format=pdf|docx|markdown`. Dateiname aus
  dem Seitennamen, `Content-Disposition: attachment`. Übersetzungen in
  sechs Sprachen. Doku: product-functions.md (dabei die dreifach eingefügte
  Vorlagenbeschreibung auf eine gekürzt), client-api.md, dependencies.md
  (Bibliotheken, Versionen, Lizenzen), README.
- **Geprüft:** `PageExportIntegrationTest`: PDF-Text (PDFBox) mit Titel,
  Pfad, Labels, Autoren und allen Blöcken, genau ein eingebettetes Bild,
  Hinweis für das externe Bild; Word-ZIP mit `document.xml` (Hyperlink,
  Nummerierung, Tabelle, Zeichnung, Heading2, Zentrierung, Farbe),
  `numbering.xml`, `styles.xml` und einem Medienteil; Markdown mit
  Überschrift, Metadatenliste und konvertiertem Inhalt; Außenstehende,
  Gäste und unbekannte Seiten 403, ungültiges Format 400; Client-API mit
  `word` und `md`; Anhangsbild einer nicht lesbaren Seite nur als
  Hinweis, für den Administrator eingebettet. Word 365 öffnet das erzeugte
  Dokument ohne Reparatur (eine Tabelle, ein Bild, zwei Listen, ein
  Hyperlink) und stellt es wie das PDF dar; beide Ausgaben wurden als
  Bild geprüft. Rauchtest: Klick auf den PDF-Eintrag im Menü löst den Download aus,
  Word und Markdown werden über die Sitzung abgerufen. Vollständiges
  `verify` lokal und CI: siehe PR.
- **Grenzen:** Kommentare, Anhangsliste und Unterseiten sind nicht
  enthalten; Space- und Baumexport sowie Import bleiben R67. Externe
  Bilder werden nicht nachgeladen. Verschachtelte Tabellen werden in Word
  als Absätze ausgegeben, Spalten sind gleich breit. Word verwendet Arial
  und Courier New (LibreOffice ersetzt sie durch Liberation). Kein Export
  des Verlaufs oder einzelner Versionen. Die LGPL 2.1 von OpenHTMLtoPDF
  gilt für die Bibliothek, nicht für das Projekt.

### R70 – Version 1.2.0 auf release/1.2 freigeben

- [x] Veröffentlicht am 29. November 2026: Tag `v1.2.0` auf dem Merge-Commit
  `96487b7` von PR #321, Tag-Lauf 46280925671 mit `verify` und Publish
  bestanden; Digests und JAR-Prüfsumme in [release.md](release.md).
- **Ziel:** Die 1.2-Linie mit Arbeitskopien, gemeinsamem Bearbeiten,
  OpenID Connect, Vorlagen, Benachrichtigungen, Volltextindex und
  Seitenexport als stabile Version freigeben.
- **Entscheidung:** Direkt `1.2.0` ohne Kandidaten (29. November 2026).
  Vorher übernommen: Spring Boot 4.2.0 (#319) und die Patch-Updates MinIO
  9.0.4, zxing 3.5.4 und Playwright 1.65.0 (#320, ersetzt die
  Dependabot-PRs #305, #295 und #297). Die Major-Sprünge htmx-spring-boot
  6.0.1 (#298) und htmx.org 4.0.1 (#306) bleiben offen und gehen in die
  Linie 1.3, sie brauchen einen eigenen Browsertest.
- **Umgesetzt:** Wartungsbranch `release/1.2` von `master` (`27eedb2`)
  abgezweigt, darauf POM und beide Dockerfiles auf `1.2.0`; README
  (Versionstabelle, Schnellstart auf `v1.2.0`), [release.md](release.md)
  mit Upgrade-Hinweisen (Changesets `1.0.20` bis `1.0.25`, optionale
  Einstellungen) und das Abnahmeprotokoll beschreiben die stabile Version.
- **Geprüft:** `./mvnw clean verify` lokal auf `release/1.2.0`; PR-Lauf der
  CI (der erste Lauf scheiterte an einem zeitabhängigen Volltext-Test, der
  zweite war grün; der Test wartet mit #323 auf den Index); Tag-Lauf mit
  `verify` und Publish. Der Push-Lauf auf `release/1.2` für denselben
  Commit scheiterte im Schritt „Install Chromium system dependencies“, nicht
  in den Tests.
- **Nachgezogen auf `master`:** POM und beide Dockerfiles auf
  `1.3.0-SNAPSHOT`, README, release.md, Abnahmeprotokoll und dieser
  Eintrag wie auf `release/1.2` mit den Daten der Veröffentlichung. PR #322
  (`release/1.2` nach `master`) wird geschlossen statt gemergt, weil er
  `master` auf `1.2.0` gesetzt hätte.
- **Grenzen:** Ohne Kandidaten gab es keinen gehosteten Upgrade-Lauf von
  1.1.0 auf die 1.2-Images vor dem Tag; die Backup-/Upgrade-/Rollbackprüfung
  der CI und das Abnahmeprotokoll für ein Zielsystem bleiben der Nachweis.
  R61 (Basisimages) ist weiterhin zurückgestellt. Die Testkorrektur aus #323
  ist auf `release/1.2` zu übernehmen. Die Screenshots der Homepage stammen
  noch aus 1.1 und sind aus einer 1.2-Installation neu aufzunehmen.

### R71 – Version 1.2.1 auf release/1.2 freigeben

- [x] Veröffentlicht am 30. November 2026 als Tag `v1.2.1` auf `df49529`
  (Merge von PR #331), [Tag-Lauf 46375622143](https://github.com/lordlamer/jknowledgeroot/actions/runs/46375622143);
  Digests und JAR-Prüfsumme in [release.md](release.md).
- **Ziel:** Claude (claude.ai, Claude Desktop) lässt sich mit einer
  1.2-Installation als Konnektor verbinden.
- **Ursache:** Der Standard-Validator der offenen Client-Registrierung lehnt
  jedes `scope` ab; claude.ai sendet die `scopes_supported` mit. Die
  Ablehnung steht nur auf DEBUG im Log.
- **Umgesetzt:** #326 auf `master`, per Cherry-pick auf `release/1.2`
  (angefragte Scopes werden ignoriert, jeder Client erhält
  `mcp:read mcp:write`, die Zustimmungsseite entscheidet); dort POM und beide
  Dockerfiles auf `1.2.1`. Auf `master` nachgezogen: README, release.md,
  Abnahmeprotokoll und dieser Eintrag; `master` bleibt auf `1.3.0-SNAPSHOT`.
- **Geprüft:** `McpIntegrationTest` registriert mit `scope`; `./mvnw clean
  verify` lokal auf `release/1.2.1` (404 Tests und JAR-Smoke-Test); PR- und
  Tag-Lauf der CI.

### R72 – Version 1.2.2 auf release/1.2 freigeben

- [x] Veröffentlicht am 1. Dezember 2026 als Tag `v1.2.2` auf `3972c37`
  (Merge von PR #334), [Tag-Lauf 46760701766](https://github.com/lordlamer/jknowledgeroot/actions/runs/46760701766);
  Digests und JAR-Prüfsumme in [release.md](release.md).
- **Ziel:** Claude verbindet sich mit 1.2 als Konnektor; Fehler der
  Anbindung stehen künftig mit Grund im Log.
- **Ursache:** Auch mit 1.2.1 scheiterte die Registrierung. Die Metadaten
  nannten nur Secret-Verfahren als `token_endpoint_auth_methods_supported`,
  claude.ai registrierte sich danach als vertraulicher Client. Belegt über
  das Apache-Log einer betroffenen Installation (gleiche 400-Antwort wie
  eine Registrierung mit `client_secret_post`); Knowledgeroot selbst hatte
  nichts geloggt.
- **Umgesetzt:** #332 auf `master`, per Cherry-pick auf `release/1.2`:
  Metadaten mit `none` und den zwei unterstützten Grants,
  `McpOAuthLogFilter` mit einer Zeile je OAuth-Schritt (INFO bei Erfolg,
  WARN mit Grund und Absender, Refresh nur DEBUG, nie Codes oder Tokens).
  Auf `release/1.2` POM und beide Dockerfiles auf `1.2.2`; auf `master`
  nachgezogen: README, release.md, Abnahmeprotokoll und dieser Eintrag;
  `master` bleibt auf `1.3.0-SNAPSHOT`.
- **Geprüft:** `McpIntegrationTest` prüft Metadaten und Logzeilen;
  `./mvnw clean verify` lokal auf `release/1.2.2` (404 Tests und
  JAR-Smoke-Test); PR- und Tag-Lauf der CI.

### R73 – Version 1.2.3 auf release/1.2 freigeben

- [x] Veröffentlicht am 8. Dezember 2026 als Tag `v1.2.3` auf `66915ca`
  (Merge von PR #339), [Tag-Lauf 48014189747](https://github.com/lordlamer/jknowledgeroot/actions/runs/48014189747);
  Digests und JAR-Prüfsumme in [release.md](release.md).
- **Ziel:** Gruppenmitgliedschaften sind in der Administration wieder
  pflegbar; MCP-Clients im Browser können sich registrieren.
- **Ursache:** Auf den Bearbeitungsseiten von Gruppe und Benutzer fehlte die
  Pflege der Mitgliedschaften ganz. Die CORS-Preflights an den
  OAuth-Endpunkten passten nicht auf die Kette des Autorisierungsservers.
- **Umgesetzt:** #336 und #338 auf `master`, per Cherry-pick auf
  `release/1.2`: `OPTIONS` auf den Endpunkten des Autorisierungsservers;
  Mitglieder einer Gruppe und Gruppen eines Benutzers als durchsuchbares
  Auswahlfeld (Tom Select 2.7.0, Kandidaten per JSON gesucht),
  Mitgliederübersicht in der Gruppenliste, Aktiv-Anzeige der Gruppen
  entfernt, Favicon, DOMPurify 3.5.1. Auf `release/1.2` POM und beide
  Dockerfiles auf `1.2.3`; auf `master` nachgezogen: README, release.md,
  Abnahmeprotokoll und dieser Eintrag; `master` bleibt auf `1.3.0-SNAPSHOT`.
- **Geprüft:** `GroupMembershipDatabaseTest`, `GroupMembershipWebTest`,
  `McpIntegrationTest` und `ApplicationSmokeIT` (Playwright);
  `./mvnw clean verify` lokal auf `release/1.2.3` (427 Tests und
  JAR-Smoke-Test); PR- und Tag-Lauf der CI.

## 11. Version 1.3 (Entwurf)

Stand: 13. Dezember 2026. Noch nicht entschieden; die Liste hält fest, was
sich aus den Grenzen der 1.2-Einträge und aus R67 als Kandidaten ergibt.
Nummern werden erst bei der Entscheidung vergeben, Reihenfolge nach
vorläufiger Gewichtung.

- **R67 – Export und Import** als Anker der Linie: Spaces und Seitenbäume
  als ZIP mit Anhängen und als Markdown, Import mit Rechteprüfung am
  Zielort. PDF und Word je Seite kommen bereits mit R69. Lokal umgesetzt
  am 13. Dezember 2026, siehe R67.
- **Betrieb mit mehreren Instanzen:** Live-Sitzungen liegen im Speicher
  einer Instanz (R63), der Mail-Arbeitsthread hat keine Sperre und kann
  doppelt senden (R66), der Nachlauf des Anhangsindex läuft je Instanz
  (R68). Datenbankgestützte Sperre für Hintergrundjobs, dokumentierte
  Sitzungsbindung für das gemeinsame Bearbeiten.
- **Nachzügler aus 1.2:** Vorlagen über Client-API und MCP (R65);
  Erwähnungsvervollständigung, Benachrichtigung bei Löschen und
  Wiederherstellen, Beobachtungen über MCP, `user.timezone` (R66);
  RP-initiated Logout und Profilabgleich bei jeder Anmeldung (R64);
  Ausdünnen von Versionen, da Autosave die Versionstabelle schneller
  füllt (R62). Erledigt: Erwähnungen (#352 mit #353, 19. Dezember 2026):
  Vorschläge nach `@` im Kommentarfeld und im Seiteneditor (aktive Leser der
  Seite, Suche nach Login und Name, ohne Mailadresse und ID, Endpunkt
  `/ui/page/{id}/mention-suggestions` nur für angemeldete Leser); Erwähnung im
  Editor als eigener Knoten `<span class="kr-mention" data-mention>`, vom
  Sanitizer nur mit gültigem Login durchgelassen; beim Veröffentlichen werden
  nur neu erwähnte Leser benachrichtigt (Art `page-mention`, Absatz als
  Auszug, `PagePublished` trägt den vorher sichtbaren Inhalt); Hervorhebung
  in Seitenansicht, Editor und Kommentaren. Grenzen: neue Hauptseiten ohne
  Vorschläge; Markdown (MCP) macht aus Erwähnungen einfachen Text.
  Erledigt: Ausdünnen von Versionen (#356, 20. Dezember 2026):
  `PageHistoryThinning` alle sechs Stunden, Versionen der letzten 30 Tage
  bleiben alle (`KR_HISTORY_KEEP_ALL`), ältere auf die letzte je Tag, nach einem
  Jahr (`KR_HISTORY_KEEP_DAILY`) auf die letzte je Woche; neueste Version,
  Titeländerungen und gelöschte Seiten bleiben immer, `0` schaltet ab.
  Erledigt: Benachrichtigung bei Löschen und Wiederherstellen, Beobachtungen
  über MCP (#357, 20. Dezember 2026): Beobachter der Seite, mitgelöschter
  Unterseiten und des Space erfahren vom Löschen (ohne Link) und vom
  Wiederherstellen aus Papierkorb oder Verlauf; eine ältere Version
  zurückholen gilt als Veröffentlichung; MCP-Werkzeuge `watch`,
  `list_watched`, `list_notifications`; Mails aus Transaktionen gehen erst
  nach dem Commit raus. Erledigt: Abmelden beim Anbieter (#358, 20. Dezember
  2026): Abmelden leitet SSO-Sitzungen an den `end_session_endpoint` des
  Anbieters weiter (`KR_OIDC_PROVIDER_LOGOUT`, Post-Logout-Redirect-URI
  `/logout/success`); `KR_OIDC_SYNC_PROFILE=true` übernimmt Name und
  verifizierte Mailadresse bei jeder Anmeldung. Erledigt: Vorlagen verwalten
  (#359, 20. Dezember 2026): `POST /api/v1/spaces/{id}/templates`,
  `GET/PUT/DELETE /api/v1/templates/{id}` und die MCP-Werkzeuge
  `create_template`, `update_template`, `delete_template`, nur für
  Space-Verwalter. Offen: `user.timezone`.
- **Abhängigkeiten aktualisieren:** Umgesetzt (#345, 13. Dezember 2026):
  htmx.org 2.0.10 → 4.0.2 und htmx-spring-boot 5.1.0 → 6.0.2 (statt
  6.0.1, ersetzt #298 und #328). Events und Event-Daten auf htmx 4
  umgestellt, 4xx/5xx werden wie bisher nicht getauscht
  (`htmx.config.noSwap`), Editoren werden vor jedem ersetzenden Tausch
  abgebaut, `HX-Trigger` für Seitenbaum und Favoriten wird am `document`
  empfangen; `ApplicationSmokeIT` prüft Zurück/Vorwärts und Favoriten.
  Offen bleibt Trivy 0.74.0 → 0.77.0 im Image-Audit. Basisimages
  (#354, #355, 19. Dezember 2026): Nach apt, glibc und shadow spielen beide
  Images beim Bauen alle Updates aus den Ubuntu-Quellen ein, statt
  Paketversionen festzuschreiben (MariaDB-Pakete bleiben beim Digest); das
  Container-Audit blockiert auf `master`, Release-Branches, Tags, im täglichen
  Lauf und in PRs, die Images oder Audit ändern, in anderen PRs warnt es nur
  ([image-security.md](image-security.md)). Offene
  Patch-Updates (Stand 13. Dezember 2026): Bouncy Castle 1.86 → 1.87
  (#327, #330) und Playwright 1.65.0 → 1.65.2 (#329); diese können vorab
  auf `master` gehen. Erledigt: `.github/dependabot.yml` überwacht neben
  Maven jetzt wöchentlich auch das Editor-Lockfile in `frontend/`
  (Tiptap-Pakete gruppiert; offen sind Tiptap 3.31.3 → 3.35.2 und
  y-tiptap 3.2.0 → 3.3.2) und die per SHA gepinnten GitHub Actions.
- **Seitenverknüpfung:** interne Links mit Vervollständigung im Editor,
  Rückverweise („welche Seiten verweisen hierher"), Umbenennen ohne tote
  Links, Papierkorb je Space mit Frist. Lokal umgesetzt am 13. Dezember 2026.
  Entscheidungen: Löschen nimmt Unterseiten mit in den Papierkorb, Frist 30
  Tage (`KR_TRASH_RETENTION`), danach endgültig mit Anhängen; Wiederherstellen
  dürfen Space-Administratoren, wer gelöscht hat und wer die Seite bearbeiten
  durfte; Linktexte umbenannter Seiten passt nur die Anzeige an; Links per
  `[[`, Button „Seite verlinken" und Vorschlägen im Link-Dialog. Umsetzung:
  Migration `1.0.26-page-links-and-trash` (`page_link`, `link_revision`,
  `deleted_at`, `deleted_by`, `trash_root`); `PageLinkIndex` (pflegt den
  Index bei jedem Anlegen und Ändern in `PageImpl` und beim Import,
  Nachlauf jede Minute, Rückverweise über die Rechte-CTE),
  `PageLinkRenderer` (aktueller Titel, markierte Links auf gelöschte
  Seiten), `PageTrashService` und `PageTrashImpl` (Löschen mit Unterseiten
  und Sperre gegen gleichzeitig angelegte Unterseiten, Liste, Wiederherstellen,
  endgültiges Löschen mit Bereinigung gespeicherter Dateien, stündlicher Lauf),
  Seiten `/spaces/{id}/trash`, Client-API `/pages/suggest`,
  `/pages/{id}/backlinks`, `/spaces/{id}/trash`, `/trash/{id}`, Editor
  `frontend/page-links.js`. Geprüft mit `PageLinkingIntegrationTest` und
  dem Abschnitt `browserPageLinks` in `ApplicationSmokeIT`. Grenzen:
  Arbeitskopien werden nicht indexiert, nur veröffentlichte Inhalte; Links
  auf Überschriften werden nicht auf Gültigkeit geprüft.
- **Diagramme mit draw.io:** Diagramme als Anhang `.drawio.svg` mit
  eingebettetem Modell speichern, so dass sie bearbeitbar bleiben und
  Anzeige, PDF-Export, Versionen und Rechte wie bei Anhängen funktionieren.
  Bearbeitung im draw.io-Editor in einem Dialog; die Editor-Adresse ist
  konfigurierbar, damit ein selbst betriebener Server statt
  embed.diagrams.net verwendet werden kann (keine Inhalte an fremde
  Dienste). Anzeige nur als `<img>`, nie als eingebettetes SVG. Als
  kleinere Ergänzung Mermaid-Diagramme als Textblock, die auch
  KI-Assistenten über MCP schreiben können. Umgesetzt (#348) am
  13. Dezember 2026 ohne Mermaid (eigener Schritt). Entscheidungen: PNG
  statt SVG (`*.drawio.png` mit doppelter Auflösung und eingebettetem Modell,
  damit PDF- und Word-Export es einbetten; ein Anhang statt SVG plus PNG),
  Standard embed.diagrams.net, über `KR_DRAWIO_URL` änderbar oder
  abschaltbar. Umsetzung: `DiagramService` (prüft PNG-Signatur und
  draw.io-Modell, ersetzt den Inhalt desselben Anhangs über
  `FileDao.replaceContent` und entfernt den alten gespeicherten Inhalt),
  `DrawioSettings`, Client-API `POST /pages/{id}/diagrams`,
  `PUT /files/{id}/diagram`, Editor `frontend/drawio.js` (Vollbild-Frame,
  Einbettungsprotokoll mit Herkunftsprüfung, Button und Doppelklick).
  Geprüft mit `DiagramIntegrationTest`, `DrawioSettingsTest` und
  `browserDiagram` in `ApplicationSmokeIT` (draw.io dort durch eine
  Testseite mit demselben Protokoll ersetzt). Diagramme lassen sich auch aus
  der Seitenansicht („Diagramm bearbeiten“, öffnet den Editor mit
  `?diagram=<Anhang>`) bearbeiten; ein ausgewähltes Diagramm und der
  Bearbeiten-Button sind im Editor hervorgehoben. Grenzen: ältere Versionen
  einer Seite zeigen das aktuelle Diagramm; neue Seiten erst nach dem ersten
  Speichern.
  Mermaid umgesetzt (#351, 14. Dezember 2026): Codeblöcke mit der Sprache
  `mermaid` werden in der Seitenansicht als Diagramm gezeichnet (Mermaid
  12.4.1, `securityLevel: strict`, Anzeige als `<img>`, Quelltext
  einblendbar), das Modul lädt nur auf Seiten mit Mermaid-Block; Button
  „Mermaid“ im Editor; der Sanitizer behält die Sprache von Codeblöcken,
  damit Markdown und MCP sie nicht verlieren. `elkjs` (EPL-2.0/GPL-3.0) ist
  nicht enthalten, Diagramme nutzen das Dagre-Layout. Grenzen: keine
  Vorschau im Editor; PDF-, Word- und Markdown-Export zeigen den Quelltext.
- **Seitenansicht und Editor überarbeiten – umgesetzt (#341,
  13. Dezember 2026):** Aus dem Klick-Entwurf wurde Variante B gewählt.
  Die Seitenansicht nutzt die volle Breite neben dem Seitenbaum; Autor
  und letzte Änderung stehen unter dem Titel; die Überschriften sind
  deutlicher abgestuft. Eine rechte Seitenspalte zeigt Inhaltsverzeichnis,
  Anhänge, Labels und Seiteninfo; die lesbaren Unterseiten erscheinen als
  Karten am Seitenende. „Teilen“ kopiert den Seitenlink. Bearbeiten und
  Anlegen nutzen eine feste Leiste mit Status und Aktionen, einen großen
  Titel und einen Editor über die verfügbare Höhe; der Seitenbaum bleibt
  sichtbar. Nebenbei behoben: Der Stern-Button erschien im Seitenkopf
  doppelt, weil der Fragmentverweis `:: button` jedes `<button>` der
  Vorlage traf. Offen: kompaktere Werkzeugleiste des Editors (bei
  1280 px zweizeilig) und eine Höchstbreite für Fließtext auf sehr
  breiten Bildschirmen.
- **Nur bei Bedarf:** Stammformen, Synonyme und CJK-Zerlegung in der
  Suche sowie stabile Blätterung im Rückfall (R68); mehrere OIDC-Anbieter
  je Installation (R64); Lastmessung mit vielen Sockets je Seite (R63).

## Nachweise der Bestandsaufnahme

- `mvn -B test` bei der ursprünglichen Bestandsaufnahme: Anwendung kompiliert unter Java 25; Testkompilierung scheitert am Konstruktoraufruf in `PageControllerTest`. Dieser Befund ist durch R01 behoben; das aktuelle Prüfergebnis steht dort.
- Maven-Dependency-Baum: alte Spring-Session- und zusätzliche SnakeYAML-Generation bestätigt.
- Isolierter Token-Test: sowohl `token.isAuthenticated()` als auch Springs Authentifizierungsprüfung liefern `false`.
- Beide vollständigen Integrationstestklassen sind mit `@Disabled` markiert. Ein vollständiger Schwachstellenscan, Deploymenttest und Restoretest wurden im Review nicht durchgeführt.

Referenzen, geprüft bei der Bestandsaufnahme:

- [Spring Boot 3.5.16: Ende des OSS-Supports](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/)
- [OWASP: Passwortspeicherung](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [HTML Sanitizer: CVE-2025-66021 und Voraussetzungen](https://github.com/OWASP/java-html-sanitizer/security/advisories/GHSA-g9gq-3pfx-2gw2)
- [HTML Sanitizer: Release mit Sicherheitsfix](https://github.com/OWASP/java-html-sanitizer/releases/tag/release-20260101.1)
- [HTML Sanitizer: Folgerelease 20260102.1](https://github.com/OWASP/java-html-sanitizer/releases/tag/release-20260102.1)
- [CKEditor: Migration der Installationsform](https://ckeditor.com/docs/ckeditor5/latest/updating/nim-migration/migration-to-new-installation-methods.html)
- [MinIO: Wartungsstatus des Serverprojekts](https://github.com/minio/minio)

Referenzen für R01:

- [Apache Maven: Distributionen](https://maven.apache.org/download.cgi)
- [Apache Maven Wrapper: Aktualisierung und Prüfsummen](https://maven.apache.org/tools/wrapper/)

Referenzen für R03:

- [Spring Security: SecurityContext und Sitzungspersistenz](https://docs.spring.io/spring-security/reference/servlet/authentication/persistence.html)
- [Spring Security: Logout und Sitzungsinvalidierung](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html)
