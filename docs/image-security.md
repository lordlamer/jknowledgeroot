# Sicherheitsprüfung der Containerimages

Der OSV-Scan für Maven und npm wird durch einen Scan der im Anwendungs- und
Datenbankimage installierten Betriebssystempakete ergänzt. Diese Prüfungen sind vor einer
Veröffentlichung erforderlich. Die Anwendung wird dabei nicht gestartet.

## Lokal ausführen

Nach Maven-Paketierung mit der aktuellen `build.revision`:

```sh
target/frontend/node/node scripts/build-container.mjs knowledgeroot:verified knowledgeroot:database-verified
target/frontend/node/node --test scripts/image-audit-policy.test.mjs scripts/release-evidence.test.mjs
target/frontend/node/node scripts/audit-image.mjs knowledgeroot:verified
target/frontend/node/node scripts/audit-image.mjs --database knowledgeroot:database-verified
target/frontend/node/node scripts/release-metadata.mjs knowledgeroot:verified knowledgeroot:database-verified --with-audits
```

Unter Windows heißen die Node-Befehle `target/frontend/node/node.exe`.
Der Buildhelfer aktualisiert den Dateizeitpunkt des JARs auf dem Host, ohne dessen
Bytes zu verändern. Damit übernimmt Docker Desktop auch erneut gebaute Archive
mit gleicher Größe und normalisiertem Maven-Zeitpunkt zuverlässig in den Kontext.
Die eingebettete JAR-Version und -Revision werden bereits vor dem Build geprüft.
Anschließend prüft `release-metadata.mjs` die Labels und die bytegleiche JAR-Kopie.
Ein Fehler lässt den Befehl scheitern; das Image gilt dann nicht als geprüft.
Nach beiden Scans bindet der abschließende Aufruf mit `--with-audits` die vollständigen
Berichte an die geprüften Images und wertet die Schweregradregel erneut aus.
Nur dann trägt das Manifest `auditsVerified: true`; Einzelheiten und Grenzen
beschreibt [release.md](release.md).

Der Scanner ist das offizielle Trivy-Image `0.74.0`, festgelegt auf
`sha256:62b1e65e8869bc4b4c6aa4fa2b21595256c7c2f6018a9d9ad61caf87187c1969`.
Ein Versionswechsel benötigt eine erneute Prüfung von Herkunft, Digest und
Berichtsformat. Die Schwachstellendatenbank wird bei jedem Lauf frisch geladen;
dieser Download benötigt Internetzugang.

Das Skript löst den lokalen Imagenamen auf eine feste Image-ID auf und exportiert
genau dieses Image. Trivy erhält nur das lesbare Imagearchiv und ein eigenes
temporäres Ausgabeverzeichnis. Docker-Socket, Repository, lokale Env-Dateien und
Registry-Zugangsdaten werden nicht in den Scancontainer eingebunden. Nach Ende
wird ausschließlich das eigens erzeugte temporäre Verzeichnis entfernt.

## Ergebnis und Freigaberegel

- `target/image-audit.json`: vollständiger Trivy-Bericht mit Paketbestand und Funden.
- `target/image-audit-summary.json`: Ergebnis, blockierende Funde, Scanner-Digest,
  Image-ID/Labels, Archiv- und Rohberichtsprüfsumme, Scanzeit und Metadaten der Schwachstellendatenbank.
- `target/database-image-audit.json` und `target/database-image-audit-summary.json`:
  dieselben Nachweise für den Datenbankstandard aus dem Produktions-Compose.
  `target/frontend/node/node scripts/audit-image.mjs --database knowledgeroot:database-verified`
  scannt das ausdrücklich übergebene lokal gebaute Datenbankimage über dessen
  feste Image-ID. Es liest keine Betreiber-Env-Datei und wählt kein Ersatzimage.
  Eigene betriebliche Overrides separat scannen.
- Exitcode 0: vollständiger erkannter OS-Paketbestand ohne blockierende Funde.
- Exitcode ungleich 0: HIGH, CRITICAL oder unbekannter Schweregrad, nicht mehr
  unterstütztes OS, fehlender Paketbestand, inkompatibler Bericht oder technischer
  Fehler. Hohe Funde blockieren auch ohne verfügbaren Fix.

LOW und MEDIUM bleiben im Bericht sichtbar und sind betrieblich zu bewerten.
Es gibt keine automatische Ausnahme und keine übernommene `.trivyignore`.
Vor jedem neuen Scan werden alte Ergebnisdateien entfernt, damit ein fehlgeschlagener
Download keinen früheren Erfolg vortäuscht. Bei einem vollständigen Scan bleiben
die Berichte auch dann erhalten, wenn die Freigaberegel anschließend fehlschlägt.

Die CI führt Policy-Tests und Scan vor dem Publish-Job aus. Berichte werden auch
bei Fehlern als `container-os-audit` für 14 Tage abgelegt; bei Tags sind sie zusätzlich
Teil des geprüften Release-Artefakts. Diese Aufbewahrung ersetzt kein dauerhaftes
Release-Archiv. Scanfehler werden nicht mit `continue-on-error` übergangen.

**Wann das Audit blockiert (Roadmap 1.3):** auf `master`, Release-Branches, Tags,
im täglichen Lauf (`schedule`, 04:17 UTC, auch manuell über `workflow_dispatch`)
und in Pull Requests, die `Dockerfile`, `deploy/Dockerfile.database`, das
Audit-Skript, die Freigaberegel oder den Workflow ändern. In allen anderen Pull
Requests setzt die CI `KR_AUDIT_ADVISORY=true`: Funde erscheinen als Warnung am
Lauf, der Schritt schlägt nicht fehl. Die Zusammenfassung sagt weiter FAIL, der
Build zeichnet dann keine verifizierten Audits auf (`release-metadata.mjs` ohne
`--with-audits`) und stellt keine Release-Assets zusammen. Neue Funde aus Ubuntu
fallen damit im täglichen Lauf auf, statt fremde Pull Requests aufzuhalten.

## Grenzen

Geprüft werden OS-Pakete des Anwendungs- und Referenzdatenbankimages anhand der vom Scanner unterstützten
Herstellerdaten. Manuell installierte Laufzeiten wie die Temurin-JRE werden damit
nicht vollständig bewertet; ihre Version und Supportlage müssen weiter separat
gepflegt werden. Auch MariaDB-Pakete aus der Herstellerquelle sind mit einer
Ubuntu-OS-Prüfung nicht vollständig auf Serverlücken untersucht; die gepflegte
Serverversion und deren Herstellerhinweise bleiben eine eigene Prüfung.
Maven-/npm-Pakete bleiben beim OSV-Scan. Abweichende Datenbankimages, Proxyimages,
Hostbetriebssystem, Konfiguration, unbekannte Lücken und die konkrete Erreichbarkeit
eines verwundbaren Codes sind nicht durch diesen Scan abgenommen.

Bei blockierenden Funden zuerst Herstellerhinweis und gepinntes Basisimage prüfen,
das Image nach einer Korrektur neu bauen und erneut scannen. Anschließend die
betroffenen Start-/Betriebstests wiederholen. Nicht einfach Schweregrade herabsetzen
oder ungeprüfte Ausnahmen hinzufügen.

## Nachprüfung vom 13. September 2026

Der erste Scan des unveränderten Kandidaten zu Commit `cf013cb` erfasste 108
OS-Pakete mit 50 MEDIUM- und vier LOW-Paketbefunden, ohne HIGH/CRITICAL.
18 der mittleren Paketbefunde betreffen sechs glibc-CVEs in jeweils drei Paketen.
Ubuntu stellt dafür `2.39-0ubuntu8.9` bereit; das am selben Tag geprüfte aktuelle
Temurin-Tag zeigte noch auf den bereits verwendeten Digest mit `2.39-0ubuntu8.8`.

Der Dockerbuild aktualisiert deshalb gezielt `libc6`, `libc-bin` und `locales`
auf die festgelegte Ubuntu-Version. Die Paketquelle bleibt die signierte
Ubuntu-Paketverwaltung; zusätzliche Repositories werden nicht eingebunden.
Sobald ein geprüftes Temurin-Basisimage diese Korrektur enthält, kann die
zusätzliche Update-Schicht entfallen. Ein zukünftig nicht mehr verfügbares
Paket lässt den Build scheitern und erfordert ein geprüftes Basisimage-Update.

Die Hersteller-Schweregrade sind keine Aussage darüber, dass verbleibende Funde
für diese Anwendung unerreichbar wären. Die Betriebsabnahme muss diese weiterhin
bewerten; insbesondere ist ein bestandener Scan kein Nachweis der Lückenfreiheit.
Das Ergebnis des abschließenden Scans steht im R16-Nachweis der [Roadmap](roadmap.md).

R17 entfernt anschließend die ungenutzte System-Schriftverwaltung samt Expat.
Die [Bewertung der Containerbefunde](container-findings.md) dokumentiert diesen
Schritt und die Voraussetzungen der verbleibenden CVEs. Der Scanner prüft
weiterhin den tatsächlichen Paketbestand ohne Ausnahmen.

## Ausgangsbefunde (R18)

Der in R18 verwendete Standard `mariadb:12.3.3` mit Digest
`sha256:ab1c3dd381940233af12512b97d47b508fd3a0f17fbe3ba388739b7bc17cbc0b`
enthält laut Scan vom 13. September 2026 **151 OS-Pakete und 33 Paketbefunde**:
26 MEDIUM, sieben LOW, keine HIGH/CRITICAL/UNKNOWN. Die Schweregradregel besteht;
das ist noch keine betriebliche Freigabe. Zwölf mittlere Befunde in `libc6` und
`libc-bin` haben bereits einen Ubuntu-Fix in `2.39-0ubuntu8.9`. Dieser fehlt noch
im Herstellerimage. Die verbleibenden Befunde betreffen unter anderem Perl,
SQLite, tar, zlib und native Systembibliotheken. Die Bewertung des App-Images
in `container-findings.md` lässt sich nicht pauschal auf einen Datenbankprozess
übertragen. Die Korrektur ist im folgenden R19-Abschnitt beschrieben.

Die separate Java-Prüfung ergab außerdem das Wartungsrelease **25.0.4.1+1**;
das damalige App-Image verwendete **25.0.4+7**. Die
[Java-Releasehinweise](https://www.oracle.com/java/technologies/javase/25-0-4-1-relnotes.html)
nennen Sicherheitskorrekturen. Die offizielle Adoptium-API bietet die neue
Temurin-JRE als Archiv an; am Prüftag war das zugehörige Docker-Hub-Tag
`25.0.4.1_1-jre-noble` nicht verfügbar. Ein bestandener OS-Scan erledigt diese
Laufzeitprüfung nicht.

## Laufzeit- und Datenbankkorrekturen (R19)

Der Dockerbuild lädt das offizielle Temurin-JRE-Archiv für **25.0.4.1+1**, prüft
dessen im Dockerfile festgelegte SHA-256-Summe und ersetzt das gesamte alte
JRE-Verzeichnis einschließlich der zugehörigen `JAVA_VERSION`-Metadaten.
Downloadwerkzeuge bleiben in einer separaten Buildstufe;
das Laufzeitimage übernimmt ausschließlich das verifizierte JRE-Verzeichnis.
Für amd64 und arm64 sind eigene Herstellerarchive und Prüfsummen festgelegt;
andere Architekturen werden abgelehnt. Lokal erprobt wird Linux/amd64.
Sobald ein geprüftes offizielles Containerimage das Release enthält, kann die
zusätzliche Buildstufe durch diesen neuen Basis-Digest ersetzt werden.

`deploy/Dockerfile.database` baut auf dem unveränderten MariaDB-12.3.3-Digest
auf und aktualisiert ausschließlich `libc6` und `libc-bin` auf
`2.39-0ubuntu8.9`. Datenbankserver und Entrypoint bleiben erhalten. Ein erster
erneuter Scan erfasst weiterhin **151 Pakete**, jetzt **14 MEDIUM und sieben
LOW**, ohne HIGH/CRITICAL/UNKNOWN. Alle zwölf zuvor behebbaren glibc-Paketbefunde
entfallen; für die 21 Restbefunde nennt der Bericht keine verfügbare Korrektur.
Die verbleibenden Voraussetzungen sind für den Datenbankbetrieb gesondert zu
bewerten; die App-Einschätzung ist keine Freigabe für den Datenbankprozess.

App und Datenbank werden gemeinsam gebaut und getestet. Das Release-Manifest
verlangt übereinstimmende Versions-/Revisionslabels beider Images und prüft die
JRE-, MariaDB- und glibc-Versionen. Die CI transportiert beide geprüften Images
gemeinsam zum Publish-Job. `KR_DB_IMAGE` ist nun verpflichtend; ein stiller
Rückfall auf das ungepatchte Herstellerimage ist ausgeschlossen. Eigene
Overrides sind weiterhin möglich und benötigen eine eigene Prüfung.

Der lokale Maven-Lauf verwendet das offizielle Windows-JDK mit ebenfalls
geprüfter SHA-256-Summe. In `actions/setup-java` wird die Adoptium-SemVer
`25.0.4+101.0.LTS` verwendet, die die API für **25.0.4.1+1-LTS** liefert.
Zusätzlich prüft die CI `JAVA_RUNTIME_VERSION` im installierten JDK, bevor
Maven läuft. Künftige Wartungsreleases erfordern ein gemeinsames Update dieser
Vorgaben und der Artefaktprüfung. Die endgültigen Testergebnisse und Imagescans
stehen im R19-Nachweis der [Roadmap](roadmap.md).

## Nachprüfung vom 18. Oktober 2026 (R37)

Die gehostete Prüfung des Branches zu R37 und der lokale Scan desselben Standes
melden in **beiden** Images einen neuen hohen Befund:
[CVE-2026-84782](https://ubuntu.com/security/CVE-2026-84782) in `openssl` und
`libssl3t64` 3.0.13-0ubuntu3.15, veröffentlicht am 29. September 2026. Ubuntu
stellt die Korrektur `3.0.13-0ubuntu3.16` bereit; die gepinnten Temurin- und
MariaDB-Digests enthalten sie noch nicht. Beide Dockerfiles erweitern deshalb die
bestehende gezielte Update-Schicht um `openssl` und `libssl3t64` in dieser
festen Version. Die Paketquelle bleibt die signierte Ubuntu-Paketverwaltung;
ein künftig fehlendes Paket lässt den Build scheitern.

Ergebnis nach dem Rebuild: App-Image **105 Pakete, 27 MEDIUM und vier LOW**
(25 CVEs); Datenbankimage **149 Pakete, 40 MEDIUM und sieben LOW** (30 CVEs).
Keine HIGH/CRITICAL/UNKNOWN, die Schweregradregel besteht, die
Artefaktzuordnung mit `--with-audits` ebenfalls. Gegenüber dem 19. September
(acht beziehungsweise 13 MEDIUM) sind zahlreiche neue mittlere Befunde
hinzugekommen. Die Bewertungen in [container-findings.md](container-findings.md)
und [database-findings.md](database-findings.md) beziehen sich weiterhin auf den
Stand vom 13. September; die neuen mittleren Befunde sind vor einer Freigabe
gemäß [Abnahmeprotokoll](operational-acceptance.md) zu bewerten. Ein bestandener
Schweregrad-Filter ist keine Produktionsfreigabe.

## Basisimages vom 17. Oktober 2026 (R38)

Docker Hub liefert seit dem 17. Oktober 2026 das offizielle Tag
`eclipse-temurin:25.0.4.1_1-jre-noble` (Digest
`sha256:3f2223fe04b750aa5a8179e29b5c9a1ddf7665fc9bb08bfe11ad01d143bc13a5`) und
einen neu gebauten `mariadb:12.3.3`-Digest
(`sha256:99c125f103f5d081ebbc9ffe064e63daf7f688ac33a5f7f29af2d7260a96debf`).
Beide wurden vor der Übernahme per `dpkg-query` geprüft: Sie enthalten
JRE **25.0.4.1+1**, glibc `2.39-0ubuntu8.9`, openssl `3.0.13-0ubuntu3.16`,
Perl `5.38.2-3.2ubuntu0.6`, `libdbi-perl 1.643-4ubuntu0.4`, FreeType
`2.13.2+dfsg-1ubuntu0.2` und libpng `1.6.43-5ubuntu0.7`. Die JRE-Archivstufe
aus R19 und die gezielten Update-Schichten beider Dockerfiles entfallen damit,
wie dort vorgesehen. Die Paketentfernungen aus R17 (fontconfig, Expat) und R20
(GPG, SQLite) bleiben bestehen; das Testfixture `DatabaseImage` verwendet
denselben MariaDB-Digest.

Ergebnis: App-Image **105 Pakete, 23 MEDIUM und vier LOW** (21 CVEs),
Datenbankimage **149 Pakete, 28 MEDIUM und sieben LOW** (24 CVEs). Für keinen
verbleibenden Befund nennt Ubuntu eine verfügbare Korrektur; alle liegen in
PCRE2, GnuTLS, dash, glibc, tar, zlib sowie den bekannten LOW-Paketen. Die
Erreichbarkeit ist in [container-findings.md](container-findings.md) und
[database-findings.md](database-findings.md) je Befund festgehalten; die
betriebliche Entscheidung bleibt offen. Vollständiges `verify`, Deploy-Smoke-Test,
Lastlauf, Wiederherstellungskette und Artefaktzuordnung mit `--with-audits`
bestehen auf den neuen Digests.

## App-Basisimage vom 27. Oktober 2026 (R45)

Am 30. Oktober 2026 blockierte der gehostete Scan des App-Images erstmals mit
einem HIGH-Befund: [CVE-2026-111497](https://ubuntu.com/security/CVE-2026-111497)
in `libbrotli1 1.1.0-2build2`, Ubuntu-Korrektur `1.1.0-2ubuntu0.1`. Docker Hub
liefert seit dem 27. Oktober 2026 einen neuen Build des Tags
`eclipse-temurin:25.0.4.1_1-jre-noble` (Digest
`sha256:ce8543ddd3070ccbeaac2106a74c9387ddeb8d47a1c43348345715c1ef245c7f`), der
per `dpkg-query` geprüft die korrigierte `libbrotli1` und zusätzlich
`zlib1g 1:1.3.dfsg-3.1ubuntu2.3` enthält; JRE **25.0.4.1+1**, glibc
`2.39-0ubuntu8.9` und OpenSSL `3.0.13-0ubuntu3.16` sind unverändert, sodass
`release-metadata.mjs` ohne Anpassung besteht. Das Dockerfile pinnt diesen
Digest; das Datenbankimage bleibt auf dem Stand von R38 (sein Scan besteht).

Ergebnis des lokalen Scans: App-Image **105 Pakete, 23 MEDIUM und vier LOW**
(21 CVEs), keine blockierenden Funde. Gegenüber R38 sind genau
`CVE-2026-111497` (libbrotli1) und `CVE-2026-85091` (zlib1g) verschwunden;
neue Befunde kamen nicht hinzu. Die Einordnung der verbleibenden Befunde in
[container-findings.md](container-findings.md) gilt weiter. Für
`mariadb:12.3.3` gibt es seit dem 27. Oktober ebenfalls einen neuen Digest;
seine Übernahme ist offen, weil der aktuelle Datenbankscan keine Korrektur
verlangt.

## apt-Korrektur in beiden Images (R60)

Am 5. November 2026 blockierte der gehostete Scan des App-Images mit
[CVE-2026-109518](https://ubuntu.com/security/CVE-2026-109518) (HIGH) in
`apt 2.8.3` und `libapt-pkg6.0t64 2.8.3`, Ubuntu-Korrektur `2.8.4ubuntu0.1`
vom 4. November 2026. Ein Scan aus der Registry zeigt denselben Befund im
gepinnten Temurin-Digest, im neueren Tag `eclipse-temurin:25.0.5_8-jre-noble`
vom 1. November und im gepinnten `mariadb:12.3.3`-Digest; kein Hersteller-Build
enthält die Korrektur bisher. Beide Dockerfiles erweitern deshalb wieder, wie
vor R38, die Basis um eine gezielte Schicht `apt-get install --only-upgrade`
mit den beiden auf `2.8.4ubuntu0.1` gepinnten Paketen; Digests, JRE, MariaDB
und glibc bleiben unverändert, `release-metadata.mjs` besteht unverändert. Die
Schicht entfällt wieder, sobald ein geprüfter Hersteller-Digest die Version
enthält.

Ergebnis des lokalen Scans mit dem gepinnten Trivy: App-Image **105 Pakete,
keine blockierenden Funde**, Datenbankimage **149 Pakete, keine blockierenden
Funde**; `dpkg-query` bestätigt `apt 2.8.4ubuntu0.1` in beiden Images.

## glibc-Korrektur in beiden Images (13. Dezember 2026)

Seit dem Trivy-Datenbankstand vom 13. Dezember 2026 blockiert der gehostete
Scan des App-Images mit CVE-2026-136270 (HIGH) in `libc6`, `libc-bin` und
`locales 2.39-0ubuntu8.9`, Ubuntu-Korrektur `2.39-0ubuntu8.13`. Der gepinnte
Temurin- und der gepinnte `mariadb:12.3.3`-Digest enthalten noch `8.9`. Die
gezielte Update-Schicht aus R60 hebt deshalb zusätzlich `libc6` und `libc-bin`
(im App-Image auch `locales`; im Datenbankimage ist es nicht installiert) auf
die gepinnte Version `2.39-0ubuntu8.13`. `release-metadata.mjs` erwartet im
Datenbankimage entsprechend `2.39-0ubuntu8.13`. Die Pakete entfallen aus der
Schicht wieder, sobald ein geprüfter Hersteller-Digest die Version enthält.

Ergebnis des lokalen Scans mit dem gepinnten Trivy: App-Image **105 Pakete,
keine blockierenden Funde**, Datenbankimage **149 Pakete, keine blockierenden
Funde**; `dpkg-query` bestätigt `2.39-0ubuntu8.13` in beiden Images.

## Ubuntu-Updates beim Bauen (19. Dezember 2026)

Am 19. Dezember 2026 blockierte CVE-2026-150246 (HIGH) in `login` und `passwd`
(`1:4.13+dfsg1-4ubuntu3.2`, Korrektur `…ubuntu3.4`) beide Images, nach apt (R60)
und glibc der dritte Fall, in dem Ubuntu die Korrektur schon hatte, die gepinnten
Hersteller-Digests aber nicht. Statt einzelne Versionen festzuschreiben, spielen
beide Dockerfiles seither beim Bauen alle Updates aus den Ubuntu-Quellen ein
(`apt-get upgrade` nur mit `/etc/apt/sources.list.d/ubuntu.sources`). Pakete aus
anderen Herstellerquellen, im Datenbankimage die MariaDB-Pakete, behalten die
Version des gepinnten Digests; `release-metadata.mjs` prüft weiter MariaDB
12.3.3. Die feste glibc-Erwartung entfällt, die Version steht weiter im Manifest.

Folge: Zwei Builds desselben Commits können sich in Ubuntu-Paketversionen
unterscheiden. Welche Versionen ein Image enthält, belegt der Trivy-Bericht mit
vollständigem Paketbestand, der jedem Release beiliegt. Lokal kann der
Docker-Cache eine ältere Update-Schicht wiederverwenden; die CI baut ohne Cache.

Ergebnis des lokalen Scans: App-Image **105 Pakete**, Datenbankimage **149
Pakete**, jeweils **keine blockierenden Funde**; MariaDB `12.3.3`, apt
`2.8.4ubuntu0.1`, glibc `2.39-0ubuntu8.13`, shadow `1:4.13+dfsg1-4ubuntu3.4`.

## Datenbankbewertung und entbehrliche Pakete (R20)

Die [gesonderte Datenbankbewertung](database-findings.md) untersucht die
MariaDB-Paketabhängigkeiten, native Verlinkung sowie Start-, Wartungs- und
Wiederherstellungswege. Der Build entfernt die ungenutzte SQLite-Bibliothek
zusammen mit ihrem einzigen installierten Verbraucher `gpg`. `gpgv`, Schlüssel
und die übrigen MariaDB-Abhängigkeiten bleiben erhalten; der Deploymenttest
prüft die Entfernung. Eigene GPG-/SQLite-Initialisierungsskripte gehören nicht
zum geprüften Betrieb. Die Bewertung erteilt keine Risikoakzeptanz und verwendet
keine Scanner-Ausnahmen. Der endgültige Scan steht im R20-Roadmapnachweis.

Quellen: [Adoptium JRE-Artefakte für Linux x64](https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture=x64&image_type=jre&os=linux&vendor=eclipse),
[Trivy v0.74.0](https://github.com/aquasecurity/trivy/releases/tag/v0.74.0),
[Imagearchive scannen](https://trivy.dev/docs/latest/target/container_image/),
[OS-Pakete und Herstellerbewertungen](https://trivy.dev/docs/dev/guide/scanner/vulnerability/),
[Ubuntu: glibc-Korrektur für Noble](https://ubuntu.com/security/CVE-2026-19499).
