# Produktionskonfiguration und Lieferprozess

Stand: R22, 13. September 2026. Dieser Stand bereitet den Betrieb vor;
[Backup und Wiederherstellung](recovery.md) sowie der [Release-Kandidat](release.md)
sind dokumentiert; die betriebliche Freigabe bleibt offen. Versionskonflikte,
Historie und Löschverhalten beschreibt [page-history.md](page-history.md). Healthchecks, Metriken und
die erweiterten Integrationstests beschreibt [monitoring.md](monitoring.md).
Der [OS-Imagescan](image-security.md) ergänzt die Paketprüfung. Für die tatsächliche
Zielumgebung steht ein [Abnahmeprotokoll](operational-acceptance.md) bereit.
Die verbleibenden nativen [Datenbankbefunde](database-findings.md) sind gesondert
bewertet. Das Datenbankimage enthält kein GPG-/SQLite-Werkzeugpaket; eigene
Initialisierungs- und Wartungsskripte dürfen diese nicht voraussetzen.

## Betriebsmodell

Der dokumentierte Standard ist **eine Anwendungsinstanz mit lokalem Dateispeicher
auf einem persistenten Volume**, MariaDB und einem vorgeschalteten HTTPS-Proxy.
Damit benötigt der Betrieb keinen MinIO-Community-Server. Für mehrere Instanzen
ist ein gemeinsam verfügbarer, gepflegter S3-Dienst gesondert auszuwählen und mit
dem vorhandenen MinIO-SDK-Treiber zu erproben. Ein Treiberwechsel kopiert keine
Bestandsdateien; siehe [storage.md](storage.md).

Das bisherige `docker-compose.yaml` bleibt eine Entwicklungsumgebung für IDE-Starts.
Seine Datenbank-/MinIO-Ports sind jetzt nur auf Loopback gebunden, Images versioniert
und Zugangsdaten verpflichtend. Das ändert keine Passwörter vorhandener Volumes.
Die Produktionsdatei [compose.production.yaml](../deploy/compose.production.yaml)
ist eine getrennte, neue Installation. Bestehende Entwicklungsvolumes nicht
ungeprüft umhängen; deren Konten und Daten müssen regulär migriert werden.

Neue Produktionsumgebungen verwenden ein gemeinsam mit der Anwendung gebautes
MariaDB-**12.3.3-LTS**-Image mit zusätzlichen Ubuntu-glibc-Korrekturen. Seine
Herstellerbasis ist auf einen festen Digest gepinnt. Die Reihe wird laut
[MariaDB-Releasehinweisen](https://mariadb.com/docs/release-notes/community-server/12.3/12.3.3)
bis Juni 2029 gepflegt. **`KR_DB_IMAGE` ist verpflichtend**, ein leerer Wert bricht
die Compose-Konfiguration ab. Nach Veröffentlichung den im Release erfassten
Datenbank-Digest verwenden; für Rollback ausdrücklich die gesicherte alte Version.
Für bestehende 12.2.2-Installationen vor dem nächsten
Compose-Start die alte Imageversion in der Env-Datei festhalten und den
[logischen Umstieg in neue Volumes](recovery.md#wechsel-von-mariadb-1222-auf-1233)
verwenden. Der geänderte Standard ist keine Freigabe für ein Upgrade bestehender
Datenbankdateien. Das Entwicklungs-Compose bleibt dafür zunächst auf 12.2.2.

## Neue Umgebung starten

1. Temurin JDK 25.0.4.1+1, Docker mit Compose, einen persistenten Datenträger und einen Host mit
   funktionierendem HTTPS-Proxy bereitstellen. Für einen lokalen Build
   die Befehle mit Versions-/Revisionsnachweis aus [release.md](release.md) verwenden.
   Ein freigegebenes Image später mit
   unveränderlichem Digest statt eines beweglichen Tags referenzieren.
2. [production.env.example](../deploy/production.env.example) außerhalb des
   Repositorys in eine zugriffsgeschützte Datei kopieren. `KR_APP_IMAGE` konkret
   und `KR_DB_IMAGE` aus demselben Release setzen. Individuelle Passwörter für root, Laufzeitkonto und Migration vergeben.
   Die beiden zuletzt genannten Werte müssen für das Initialisierungsskript
   mindestens 32 Zeichen aus `A–Z`, `a–z`, `0–9`, `_`, `-` enthalten; beispielsweise
   jeweils `openssl rand -hex 32` verwenden. Die Anwendung selbst verlangt diese
   eingeschränkte Zeichenmenge nicht für extern eingerichtete Datenbanken.
3. `KR_BOOTSTRAP_LOGIN` und ein individuelles Bootstrap-Passwort setzen; die
   Regeln aus [installation.md](installation.md) gelten weiterhin. Keine
   Zugangsdaten in Kommandozeilenargumente, Git oder Containerimages schreiben.
4. Mit expliziter Datei und Projektname zunächst prüfen und danach starten:

   ```sh
   docker compose --project-name knowledgeroot-prod --env-file /secure/knowledgeroot.env -f deploy/compose.production.yaml config --quiet
   docker compose --project-name knowledgeroot-prod --env-file /secure/knowledgeroot.env -f deploy/compose.production.yaml up -d
   ```

5. Den Proxy wie unten konfigurieren und über die HTTPS-Adresse anmelden.
   Bootstrap-Werte danach aus der Konfiguration entfernen und den App-Container
   neu erstellen. Passwörter in der Env-Datei ändern keine Konten einer bereits
   initialisierten Datenbank; Passwortrotation benötigt zusätzlich die passende
   Datenbankänderung. Die Datenbank-Initialisierung läuft nur bei leerem Volume.

Nur `127.0.0.1:8081` wird auf dem Host veröffentlicht; Datenbank und Dateien haben
keine öffentlichen Ports. App-Port und bestehende Dienste vor dem Start auf
Kollisionen prüfen. Die Compose-Datei verwendet eigene benannte Volumes. Beim
regulären Stoppen niemals `down --volumes` einsetzen: Das würde Daten löschen.
Backups müssen Datenbank und Objekte zusammen erfassen; Skripte und Restore-Abnahme
stehen in [recovery.md](recovery.md).

Das Image verwendet Temurin `25.0.4_7-jre-noble` mit festem Digest und startet als
UID/GID `10001:10001`. Eine gezielte Ubuntu-glibc-Aktualisierung ergänzt die im
Basisimage noch fehlende Korrektur; Version und Scan sind in [image-security.md](image-security.md)
beschrieben.
System-Schriftverwaltung und deren Expat-Abhängigkeit sind für den vorhandenen
Webserver entfernt; serverseitiges Schriftrendering benötigt eine gesonderte
Abhängigkeitsprüfung. [container-findings.md](container-findings.md) bewertet die
verbleibenden Befunde. Das Root-Dateisystem ist im Produktions-Compose nur lesbar;
Capabilities sind entfernt und Privilegienausweitung deaktiviert. Ein neues
Datei-Volume übernimmt die Besitzrechte aus dem Image. Vorhandene Bind-Mounts
müssen passend für UID 10001 eingerichtet sein. `/tmp` ist ein begrenztes
512-MiB-tmpfs; parallele große Uploads benötigen mehr Platz oder ein geeignetes
privates temporäres Volume. Grenzen stehen in [storage.md](storage.md).

Seit R13 prüft der eingebaute Container-Healthcheck Readiness einschließlich
Datenbank und Speicher. `up --wait` wartet auf diesen Zustand. Ein unhealthy-Status
löst unter Compose keine automatische Neustartschleife aus; Betriebsregeln und
Anpassungen bei direktem TLS stehen in [monitoring.md](monitoring.md).

## Produktionsprofil und Datenbankrechte

Das Image aktiviert `production`; beim direkten JAR-Start
`--spring.profiles.active=production` verwenden. Folgende Werte sind verpflichtend:

Beim direkten JAR-Start außerdem `KR_STORAGE_DRIVER=file` und ein persistentes
`KR_FILE_STORAGE_DIR` setzen; Compose setzt diese beiden Werte bereits.

| Variable | Zweck |
| --- | --- |
| `KR_DB_URL` | URL einer bereits angelegten MariaDB-Datenbank |
| `KR_DB_USER`, `KR_DB_PASSWORD` | Eigenes Laufzeitkonto |
| `KR_MASTER_KEY` | Mindestens 32 zufällige Zeichen; verschlüsselt gespeicherte TOTP-Secrets des zweiten Faktors. In Produktion Pflicht, mit den Backups aufbewahren, nicht beiläufig wechseln |
| `KR_MIGRATION_USER`, `KR_MIGRATION_PASSWORD` | Eigenes Migrationskonto auf derselben Datenbank |
| `KR_PUBLIC_URL` | Optional, empfohlen sobald der MCP-Server eingeschaltet ist: öffentliche HTTPS-Origin, die als Aussteller und Zielgruppe der OAuth-Tokens dient (siehe [mcp.md](mcp.md)); auch für die Passwort-Wiederherstellung |
| `KR_DRAWIO_URL` | Optional, Standard `https://embed.diagrams.net`: Adresse des draw.io-Editors für Diagramme (nur HTTPS, HTTP nur für localhost). Der Browser lädt den Editor von dort; die Diagramme bleiben im Browser, bis sie als PNG-Anhang gespeichert werden. Leer blendet Diagramme aus; ein eigener draw.io-Server (z. B. das Image `jgraph/drawio`) vermeidet fremde Dienste |
| `KR_TRASH_RETENTION` | Optional, Standard `30d`: so lange bleiben gelöschte Seiten im Papierkorb ihres Space; `0` löscht nie automatisch |
| `KR_HISTORY_KEEP_ALL` | Optional, Standard `30d`: so lange bleiben alle Versionen einer Seite; ältere dünnt ein Job alle sechs Stunden auf die letzte Version je Tag aus. Die neueste Version, Titeländerungen und Versionen gelöschter Seiten bleiben immer; `0` schaltet das Ausdünnen ab |
| `KR_HISTORY_KEEP_DAILY` | Optional, Standard `365d`: bis zu diesem Alter bleibt eine Version je Tag, danach eine je Woche |

root und identische Benutzernamen für beide Aufgaben werden abgelehnt. Die
Anwendung prüft fehlende Einstellungen früh, ohne deren Werte auszugeben. Im
Produktionsprofil sind Template-Cache, Secure-/HttpOnly-Sitzungscookies und
SameSite=Lax aktiv. Das Deaktivieren dieser Schutzeinstellungen, Demodaten oder
die Kombination mit `development` verhindert den Start. Lokale IntelliJ-Starts
im Entwicklungsprofil bleiben möglich.
Die Hibernate-Verbindungsübersicht wird im Produktionsprofil unterdrückt, weil
MariaDB-Metadaten-URLs das Passwort enthalten können. Starttests prüfen auch,
dass keine JDBC-Passwortparameter im Log erscheinen.

Das Laufzeitkonto erhält ausschließlich `SELECT, INSERT, UPDATE, DELETE` auf
`knowledgeroot.*`. Liquibase verwendet eine separate Verbindung mit
`SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES` auf
derselben Datenbank. Keines der beiden Konten benötigt globale Rechte,
Benutzerverwaltung oder `GRANT OPTION`. Datenbank/Benutzer werden vorab vom
Betreiber beziehungsweise dem Initialisierungsskript eingerichtet. Der
Erst-Administrator wird anschließend über das Laufzeitkonto angelegt.

Liquibase läuft weiterhin beim Anwendungsstart. Deshalb sind die Migrationsdaten
im gestarteten Prozess vorhanden und bei jedem Start erforderlich. Die Trennung
begrenzt das verwendete Laufzeitkonto, entfernt aber nicht sämtliche DDL-Zugangsdaten
aus dem Prozess. Eine spätere Auslagerung in einen separaten Migrationsjob benötigt
eine explizite Schema-Versionsprüfung. Vor Upgrades andere Instanzen stoppen.

## HTTPS, Proxy-Vertrauen und Cookies

Clients greifen ausschließlich über HTTPS zu. Der App-Port ist nur für den
vertrauenswürdigen Proxy bestimmt; reines HTTP ist kein nutzbarer Produktionslogin,
weil Sitzungscookies als Secure ausgegeben werden. Alternativ kann das JAR über
die regulären `server.ssl.*`-Einstellungen selbst TLS terminieren.

Standardmäßig ignoriert `KR_FORWARD_HEADERS_STRATEGY=none` Forwarded-Header.
Für einen vorgeschalteten Proxy `KR_FORWARD_HEADERS_STRATEGY=native` und
`KR_TRUSTED_PROXY_PATTERN` auf einen Java-Regulärausdruck **der tatsächlich am
App-Socket sichtbaren Proxy-Adresse** setzen. Beispiel für genau `192.0.2.10`:
`192[.]0[.]2[.]10`. Bei Docker-NAT kann dies die Bridge-Gateway-Adresse sein,
nicht `127.0.0.1`. Diese Adresse in der konkreten Umgebung feststellen und
Netzwerkzugriff entsprechend begrenzen. Keine pauschalen privaten Netzbereiche
oder `.*` vertrauen. Der Default `(?!)` vertraut niemandem; native ohne
angepasste Vertrauensregel wird abgelehnt.

Das [nginx-Beispiel](../deploy/nginx.conf.example) ersetzt fremde Forwarded-Header
am einzigen öffentlichen Eingang und setzt Schema, Client-IP und Port selbst.
Hostname/Zertifikate anpassen und nginx-Konfiguration vor Übernahme prüfen.
Tomcat verarbeitet nur Header einer vertrauenswürdigen Gegenstelle und löst
Proxy-Ketten von rechts nach links auf. Diese effektive Gegenstellenadresse
verwendet auch die Login-Drosselung. Bei `none` teilen Clients hinter einem
Proxy dessen Quoten. Weitere Proxys verlangen eine bewusst angepasste Vertrauenskette.

Abnahme am tatsächlichen Host: HTTP leitet auf HTTPS um, Login/Logout funktionieren,
SESSION-Cookies tragen Secure/HttpOnly/SameSite, HTTPS-Antworten enthalten HSTS,
Redirects bleiben auf der öffentlichen HTTPS-Adresse und fremde
`X-Forwarded-For`-Werte verändern keine Login-Quote. Ein Proxy-/Zertifikatssetup
für die konkrete Domain ist nicht durch die Konfigurationsdatei allein erledigt.

### Live-Bearbeiten hinter dem Proxy

Das gemeinsame Bearbeiten (R63) hält je offenem Editor einen WebSocket unter
`/ui/page/{id}/collab`. Der Proxy muss den Upgrade durchreichen; das
nginx-Beispiel setzt dafür `proxy_http_version 1.1` sowie die Header
`Upgrade` und `Connection`. Die Leerlaufzeit (`proxy_read_timeout`)
darf kurz sein, der Browser sendet alle 15 Sekunden einen Lebenszeichen.
Die Live-Sitzungen liegen im Speicher der Instanz. Mehrere Instanzen hinter
einem Lastverteiler brauchen deshalb eine Bindung je Seite, siehe
[Mehrere Instanzen](#mehrere-instanzen). Ohne WebSocket arbeitet der Editor
nach wenigen Sekunden ohne Live-Anzeige weiter.

### Mehrere Instanzen

Seit Roadmap 1.3 können mehrere Anwendungsinstanzen dieselbe Datenbank nutzen.
Voraussetzungen und Verhalten:

- **Gemeinsam:** Datenbank, Anmeldesitzungen (liegen per Spring Session in der
  Datenbank), Login-Sperren und Mail-Warteschlange. Der Dateispeicher muss für
  alle Instanzen derselbe sein: ein gemeinsamer S3-Dienst oder ein gemeinsames
  Volume, siehe [Betriebsmodell](#betriebsmodell).
- **Hintergrundjobs** laufen auf je einer Instanz: Link- und Anhangsindex,
  Sammelmails, Papierkorb, Ausdünnen der Versionen, Aufräumen von Mails,
  Benachrichtigungen und MCP-Verbindungen. Jeder Job hält dafür einen Lease in
  der Tabelle `cluster_lease` und erneuert ihn bei jedem Lauf. Stoppt die
  Instanz, übernimmt eine andere nach zwei Intervallen und einer Minute, bei
  den minütlichen Jobs also nach drei Minuten, bei den sechsstündlichen nach
  13 Stunden.
- **Mails** versenden alle Instanzen; jede beansprucht eine Mail vor dem
  Senden in der Datenbank, sodass keine doppelt hinausgeht.
- **Live-Bearbeiten:** Eine Seite wird auf genau einer Instanz live bearbeitet
  (Lease `collab:page:<id>`, alle 30 Sekunden erneuert, frei nach 90 Sekunden
  ohne Erneuerung). Erreicht ein Bearbeiter eine andere Instanz, lehnt diese
  den WebSocket mit Code 4503 ab; der Editor meldet das und speichert als
  Arbeitskopie. Damit das nicht vorkommt, leitet der Proxy alle WebSockets
  einer Seite an dieselbe Instanz, zum Beispiel mit nginx:

  ```nginx
  upstream knowledgeroot { server 10.0.0.11:8081; server 10.0.0.12:8081; }
  upstream knowledgeroot_collab {
      hash $request_uri consistent;   # /ui/page/{id}/collab: eine Instanz je Seite
      server 10.0.0.11:8081; server 10.0.0.12:8081;
  }
  location ~ ^/ui/page/[0-9]+/collab$ {
      proxy_pass http://knowledgeroot_collab;
      # dieselben proxy_set_header-Zeilen und Timeouts wie in location /
  }
  ```
- **`KR_INSTANCE_ID`** benennt die Instanz in `cluster_lease` und im Log.
  Leer nimmt die Anwendung Hostname und Prozess-ID; das genügt, solange jede
  Instanz einen eigenen Hostnamen hat (Container tun das).
- **Updates:** Liquibase sperrt Migrationen selbst. Vor einem Update mit
  Schemaänderung trotzdem alle Instanzen bis auf eine stoppen und erst nach
  deren Start wieder hochfahren (siehe oben).

Grenzen: Ändert eine Anfrage auf Instanz B die Arbeitskopie einer Seite, die
auf Instanz A live bearbeitet wird (API, MCP, Verwerfen), bekommen die Editoren
auf A keine Meldung; die Hinweise auf Veröffentlichen und Verwerfen erscheinen
nur auf der Instanz, auf der es geschah. Die Begrenzung auf 240 MCP-Aufrufe je
Benutzer und Minute gilt je Instanz; bei zwei Instanzen sind also bis zu doppelt
so viele Aufrufe möglich.

Der [lokale HTTPS-Proxytest](proxy-testing.md) prüft das nginx-Beispiel mit eigenen
Testzertifikaten, Login/Logout, Cookies, Redirects und gefälschten Forwarded-Headern
gegen das Produktions-Compose. Er ergänzt die CI; die Abnahme am Zielhost bleibt
weiterhin erforderlich.

## CI und Veröffentlichung

Der GitHub-Workflow prüft PRs und `master` mit Leserechten, Maven-Verify, Containerbuild
und einem entbehrlichen Compose-Start samt Neustart. PRs erhalten keine Registry-
Zugangsdaten und veröffentlichen keine Images. Alle verwendeten Actions sind auf
vollständige Commit-SHAs festgelegt. Die Actions-Versionen und Basisimages müssen
weiterhin regelmäßig geprüft und aktualisiert werden.

Jeder grüne Lauf auf `master` veröffentlicht die dort geprüften Images
automatisch und ohne Freigabe als `lordlamer/knowledgeroot:latest` und
`database-latest`; ein Lauf, dessen Commit beim Publizieren nicht mehr die
Spitze von `master` ist, überspringt das, damit `latest` nie zurückspringt.
`latest` ist damit der letzte gemergte Entwicklungsstand, keine freigegebene
Version. Nur Pushes eines Tags wie `v1.0.0` oder `v1.0.0-rc.3` starten den
separaten Publish-Job; seit R43 läuft er ohne manuelle Freigabe, der Tag-Push
ist die Entscheidung. Davor wird geprüft, dass der Tag der Maven-Version
entspricht, der Commit zu `origin/master` oder einem Wartungsbranch
`release/*` gehört und der gesamte Verify-Job erfolgreich war. Pushes und
Pull Requests auf `release/*` durchlaufen denselben Verify-Job wie `master`,
veröffentlichen aber kein `latest`. Beide Publish-Jobs laden exakt die im Verify-Job erzeugten
App-/Datenbankimages und bauen nicht erneut; der Tag-Job veröffentlicht
Versions- und Commit-Tags gemäß [release.md](release.md) und legt anschließend
ein GitHub-Release mit der geprüften JAR, dem Manifest, den Auditberichten und
`SHA256SUMS` an. Produktive Deployments referenzieren Digests, nicht `latest`.

Im Repository verhindern seit dem 19. September aktive Rulesets Force-Pushes
und Löschen von `master` sowie Ändern und Löschen bestehender `v*`-Tags.
Zusätzlich verlangt `master` einen Pull Request mit erfolgreichem `verify` und
aktuellem Basisbranch; eine fremde Review-Freigabe ist beim alleinigen
Entwickler
nicht erforderlich. Eine GitHub-Umgebung mit Reviewer gibt es seit R43 nicht
mehr: Wer einen Tag `v*` pusht, veröffentlicht damit nach erfolgreichem
`verify` Images und GitHub-Release. `DOCKERHUB_USERNAME` und
`DOCKERHUB_TOKEN` liegen als Repository-Secrets vor und werden von beiden
Publish-Jobs verwendet; ein eigenes, auf das Repository
`lordlamer/knowledgeroot` begrenztes Docker-Hub-Token ist empfohlen. Das
bestehende Imageziel ist `lordlamer/knowledgeroot`; bei einem Fork anpassen.
Das Freigabemodell, die verbleibenden Sicherungen und der Weg zurück zu einer
manuellen Bestätigung stehen in
[repository-protection.md](repository-protection.md). Der Publish-Ablauf ist
mit `v1.0.0-rc.2` und `v1.0.0-rc.3` nachgewiesen ([release.md](release.md)).
Der separate Travis-Workflow bleibt eine reine Prüfung ohne Veröffentlichung.

## Prüfungen und Grenzen

`ProductionConfigTest` prüft Pflichtwerte und unsichere Overrides. Der bestehende
JAR-/Browsertest verwendet jetzt ein isoliertes TLS-Zertifikat, getrennte
Migrationszugänge und einen echten MariaDB-Laufzeitbenutzer ohne DDL-Rechte.
Er prüft Cookies/HSTS, Anmeldung und Neustart, alte Funktionen, beide Speicherwege
sowie ignorierte beziehungsweise vertrauenswürdig weitergeleitete Client-IP-Ketten.

`sh deploy/smoke-test.sh knowledgeroot:verified knowledgeroot:database-verified` erzeugt ein zufällig benanntes,
entbehrliches Compose-Projekt mit eigenen Passwörtern und Volumes und entfernt
**nur dieses Testprojekt einschließlich seiner Volumes** beim Ende. Es prüft
Ersteinrichtung, HTTP-Erreichbarkeit des internen App-Ports, UID, Schreibrechte,
verweigerte DDL und Neustart. Das ersetzt keinen HTTPS-Test des produktiven Proxys.
Gehostete GitHub-Ausführung, Registry-Push, Domain/Zertifikate und die endgültige
Freigabe der tatsächlichen Betriebsumgebung bleiben externe Abnahmen. Der zusätzliche
Restore-/Upgrade-/Rollbacktest ist in [recovery.md](recovery.md) beschrieben.

Referenzen: [Spring Boot: eingebetteter Server und Proxy-Konfiguration](https://docs.spring.io/spring-boot/how-to/webserver.html),
[Spring Session: Cookie-Konfiguration](https://docs.spring.io/spring-session/reference/configuration/common.html),
[GitHub: Docker-Images veröffentlichen](https://docs.github.com/en/actions/tutorials/publish-packages/publish-docker-images),
[Temurin-Image](https://hub.docker.com/_/eclipse-temurin/).
