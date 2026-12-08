# Release und Freigabe

Die Version **1.2.3** ist seit dem 8. Dezember 2026 als Tag `v1.2.3` auf
Commit `66915caf774dd0d164bcf891c69d6799cfecf60d` (`release/1.2`, Merge von
PR #339) veröffentlicht: Der
[Tag-Lauf 48014189747](https://github.com/lordlamer/jknowledgeroot/actions/runs/48014189747)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.2.3`, Digest
`sha256:759b02688942eb29da1f34542589100e2af1175b32254788c4a28ad21f9ef2c3`;
`lordlamer/knowledgeroot:database-v1.2.3`, Digest
`sha256:fd43f60daaaf285e04fe150a8d59da3fd1882fb67e51858c63aa2d5d8092824d`)
und das
[GitHub-Release v1.2.3](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.2.3)
mit `knowledgeroot-1.2.3.jar` (SHA-256
`bd92c34f0a475e609188c60cc31beff82d659ae7afe595d6a85038f56e6ed0e9`),
`SHA256SUMS`, Manifest und Auditberichten angelegt. Gegenüber 1.2.2 enthält sie
#336: CORS-Preflights (`OPTIONS`) an die Endpunkte des
MCP-Autorisierungsservers landeten in der Web-Kette und wurden auf `/login`
umgeleitet, so dass sich ein MCP-Client im Browser nicht registrieren konnte;
jetzt beantwortet der CORS-Filter sie. Und #338: In der Administration lassen
sich die Mitglieder einer Gruppe und die Gruppen eines Benutzers wieder
bearbeiten, jeweils in einem durchsuchbaren Auswahlfeld (Tom Select); die
Gruppenliste zeigt Mitgliederzahl und erste Logins, die wirkungslose
Aktiv-Anzeige der Gruppen entfällt. Dazu kommen ein Favicon aus dem App-Icon
und DOMPurify 3.5.1 im Editor (GHSA-hrxw-jjj6-2g2j, GHSA-qm7q-q8h9-jg8q). Keine
neuen Changesets und keine neuen Einstellungen; das Upgrade von 1.2.0 bis
1.2.2 tauscht das App-Image.

Die Version **1.2.2** ist seit dem 1. Dezember 2026 als Tag `v1.2.2` auf
Commit `3972c371cebdf5e2cb5c8f775b10bb4c7ec57d51` (`release/1.2`, Merge von
PR #334) veröffentlicht: Der
[Tag-Lauf 46760701766](https://github.com/lordlamer/jknowledgeroot/actions/runs/46760701766)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.2.2`, Digest
`sha256:4e1580a5991e5eeb43716e2db6167d8884df65e0c8364b5569a82aba108401b0`;
`lordlamer/knowledgeroot:database-v1.2.2`, Digest
`sha256:6995a5cb2dfc33990749eb43e9641b8c17cfc9031869913163a693f9d71524a6`)
und das
[GitHub-Release v1.2.2](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.2.2)
mit `knowledgeroot-1.2.2.jar` (SHA-256
`2e0f258a4bf5ca38c8943977738b7a43b131e45b86c84311a634a0d29887a2ab`),
`SHA256SUMS`, Manifest und Auditberichten angelegt. Gegenüber 1.2.1 enthält sie
#332: Die Metadaten des Autorisierungsservers boten unter
`token_endpoint_auth_methods_supported` nur Secret-Verfahren an, nicht `none`;
claude.ai registrierte sich daher als vertraulicher Client und wurde
abgelehnt. Jetzt nennen die Metadaten nur, was angenommen wird (`none`,
Grants `authorization_code` und `refresh_token`), und `McpOAuthLogFilter`
schreibt jeden OAuth-Schritt eines Assistenten als INFO bzw. WARN mit Grund ins
Log. Keine neuen Changesets und keine neuen Einstellungen; das Upgrade von
1.2.0 oder 1.2.1 tauscht das App-Image.

Die Version **1.2.1** ist seit dem 30. November 2026 als Tag `v1.2.1` auf
Commit `df4952962ac6fea8b1ff54bed9b38b463acce9b1` (`release/1.2`, Merge von
PR #331) veröffentlicht: Der
[Tag-Lauf 46375622143](https://github.com/lordlamer/jknowledgeroot/actions/runs/46375622143)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.2.1`, Digest
`sha256:7551954dceadae6d33e78b15a4fd0040c0c60408d0aa04466b36e5e32aad3920`;
`lordlamer/knowledgeroot:database-v1.2.1`, Digest
`sha256:0c569fa4e98a0872d5c2fc9ccfcfeb955c1d8e97da77f834d0826bf64bda7a3f`)
und das
[GitHub-Release v1.2.1](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.2.1)
mit `knowledgeroot-1.2.1.jar` (SHA-256
`bd60e3be354fdfed2fe12fbd2f873e5eaa1fee9dd146cb1ad16031ad0b38be54`),
`SHA256SUMS`, Manifest und Auditberichten angelegt. Gegenüber 1.2.0 enthält sie
nur die Korrektur der MCP-Client-Registrierung (#326): claude.ai schickt bei
der Registrierung die `scopes_supported` als `scope` mit, was 1.2.0 mit
`invalid_scope` ablehnte, so dass sich Claude nicht als Konnektor verbinden
ließ. Keine neuen Changesets und keine neuen Einstellungen; das Upgrade von
1.2.0 tauscht das App-Image.

Die Version **1.2.0** ist seit dem 29. November 2026 als Tag `v1.2.0` auf
Commit `96487b7e0aa8a8ed6b4dca83ae0ca8e552874133` (`release/1.2`, Merge von
PR #321) veröffentlicht: Der
[Tag-Lauf 46280925671](https://github.com/lordlamer/jknowledgeroot/actions/runs/46280925671)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.2.0`, Digest
`sha256:66d203327e0ab78de1f1e4c1b1baf4afa6f5ac25029ea567c088d1e94e5bf079`;
`lordlamer/knowledgeroot:database-v1.2.0`, Digest
`sha256:9f7fd616c953544cdd398bda67fbc59a5494990d96aa1984b2d18ed1539ed129`)
und das
[GitHub-Release v1.2.0](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.2.0)
mit `knowledgeroot-1.2.0.jar` (SHA-256
`54257e0a1e78c6bcfee94bb31a027f0716f438d40a728972e6998adbec481853`),
`SHA256SUMS`,
Manifest und Auditberichten angelegt. Es gab keinen Kandidaten; die Linie ging
direkt als stabile Version hinaus (Entscheidung vom 29. November 2026). Der
Wartungsbranch `release/1.2` ist von `master` (`27eedb2`) abgezweigt.
Gegenüber 1.1.0 enthält sie
Arbeitskopien mit automatischem Speichern (R62), gemeinsames Bearbeiten in
Echtzeit (R63), die Anmeldung über OpenID Connect (R64), Seitenvorlagen und
Anhänge über Client-API und MCP (R65), das Beobachten von Seiten und Spaces mit
Benachrichtigungen (R66), den Volltextindex (R68), den Seitenexport als PDF,
Word und Markdown (R69) sowie Spring Boot 4.2.0 (#319) und die Patch-Updates
für MinIO, zxing und Playwright (#320). Beim ersten Start nach dem Upgrade von
1.1 laufen die Changesets `1.0.20-working-copy` bis `1.0.25-search-index`;
vorher ein Backup gemäß [recovery.md](recovery.md) anlegen. Neue Einstellungen
sind optional und standardmäßig aus (`KR_NOTIFICATIONS_ENABLED`, `KR_OIDC_*`,
siehe `deploy/production.env.example`). Weiterleitungen tragen seit Spring Boot
4.2.0 einen relativen `Location`-Header
([dependencies.md](dependencies.md#spring-boot-migration)). Das ist die
stabile Version der 1.2-Linie; die Abnahme auf einem konkreten Zielsystem
bleibt Sache des Betreibers
([operational-acceptance.md](operational-acceptance.md)).
Spätere 1.2.x-Korrekturen entstehen auf `master` und werden auf `release/1.2`
übernommen; `master` selbst trägt seit dem 29. November 2026 die nächste Linie
als `1.3.0-SNAPSHOT`, `latest` entsteht daraus. Tags mit SNAPSHOT-Version lehnt
die Artefaktprüfung ab; ein Kandidat oder Release der 1.3-Linie bekommt vorher
eine eigene Version in POM und Dockerfiles.

Die Version **1.1.0** ist seit dem 6. November 2026 als Tag `v1.1.0` auf
Commit `7b02c9d8fdc6600b4c926768fffb4df5687720ca` (`release/1.1`) veröffentlicht: Der
[Tag-Lauf 42288713995](https://github.com/lordlamer/jknowledgeroot/actions/runs/42288713995)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.1.0`, Digest
`sha256:3f973bb042cfb434ee43fa7f62c8efccd69feb1e464b352509f3f27b5fac9082`;
`lordlamer/knowledgeroot:database-v1.1.0`, Digest
`sha256:7643e978c753c2d8e1abea2bd32d586a6a323cb10c3d25328613bf3bea1cd9de`) und das
[GitHub-Release v1.1.0](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.1.0)
mit `knowledgeroot-1.1.0.jar` (SHA-256
`bb4d5467edddb91d1f46a5772e6c7d76794e8dff0266dad1daf5fb89f92182b6`), `SHA256SUMS`,
Manifest und Auditberichten angelegt. Gegenüber `1.1.0-rc.1` enthält sie die
Sprachen der Oberfläche (R57), Spring Boot 4.1.2 mit den gegen den echten
Server geprüften Sitzungstests (#301), die CI-Korrektur der Release-Assets
(R56), den neuen GitHub-Auftritt (R58) und die apt-Korrektur für
`CVE-2026-109518` in beiden Images (R60). Das ist die stabile Version der
1.1-Linie; die Abnahme auf einem konkreten Zielsystem bleibt Sache des
Betreibers ([operational-acceptance.md](operational-acceptance.md)). Spätere
1.1.x-Korrekturen entstehen auf `master` und werden auf `release/1.1`
übernommen. Die 1.0-Linie liegt auf `release/1.0` mit der Version `1.0.0`.
Tags mit SNAPSHOT-Version lehnt die Artefaktprüfung ab.

Die Version **1.0.0** ist seit dem 1. November 2026 als Tag `v1.0.0` auf
Commit `0329927c46bc21c4c9eae22ce1dc21f7a721c863` (`release/1.0`) veröffentlicht: Der
[Tag-Lauf 41354063652](https://github.com/lordlamer/jknowledgeroot/actions/runs/41354063652)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.0.0`, Digest
`sha256:b9645088c98506340278854ee36b9e3cd5e081ccd735d59a8c0cf3569523cb94`;
`lordlamer/knowledgeroot:database-v1.0.0`, Digest
`sha256:f36859294bd2b3f49bf80320bd74aaf76e574da3ae86fb0c6f789c7a508120eb`) und das
[GitHub-Release v1.0.0](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.0.0)
mit `knowledgeroot-1.0.0.jar` (SHA-256
`00a20039d9c83b6164de7308b4a5964e94646a440942714a40d427867a376228`), `SHA256SUMS`, Manifest und Auditberichten angelegt. Gegenüber `1.0.0-rc.3` enthält sie nur die
Sicherheitskorrekturen vom Oktober (R45, R46, R50) und die CI-Änderungen für
den Release-Branch (R43, R47, R56). Das ist die stabile Version der 1.0-Linie;
die Abnahme auf einem konkreten Zielsystem bleibt Sache des Betreibers
([operational-acceptance.md](operational-acceptance.md)).

Die Version **1.1.0-rc.1** ist seit dem 1. November 2026 als Tag `v1.1.0-rc.1` auf
Commit `8706f27b20190162e57567b1fcf6ffa1ab91621d` (`master`) veröffentlicht: Der
[Tag-Lauf 41354063023](https://github.com/lordlamer/jknowledgeroot/actions/runs/41354063023)
bestand `verify`, und der Publish-Job hat beide Images auf Docker Hub gelegt
(`lordlamer/knowledgeroot:v1.1.0-rc.1`, Digest
`sha256:224416a457e71cd550826a286e580bc3ef2e789be82cbb480b453ad2f860c73e`;
`lordlamer/knowledgeroot:database-v1.1.0-rc.1`, Digest
`sha256:27c91dc4494e410bf6c51763a90ffe03aa102dd9dcc60fdb079a4ff53de7beeb`) und das
[GitHub-Release v1.1.0-rc.1](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.1.0-rc.1)
mit `knowledgeroot-1.1.0-rc.1.jar` (SHA-256
`cc5754021ed6c9099f87d4d7642992eb1b3e9f5d8d05902380debd3b0a59d92a`), `SHA256SUMS`, Manifest und Auditberichten angelegt, als Vorabversion markiert. Der Kandidat enthält gegenüber 1.0.0 den zweiten
Faktor (R49), Spaces (R51), den MCP-Server mit OAuth 2.1 und vollständigem
Werkzeugsatz (R52, R54), das Graphit-Theme (R53) und die Client-API der
mobilen App (R44). Für ein Upgrade von 1.0 muss vorher `KR_MASTER_KEY` gesetzt
sein ([authentication.md](authentication.md#zweiter-faktor-totp)); die
Changesets `1.0.15` bis `1.0.18` laufen beim Start (in 1.1.0 zusätzlich
`1.0.19-user-language` aus R57). Der Kandidat ist durch `1.1.0` auf
`release/1.1` abgelöst.

Ein erster Versuch mit denselben Tag-Namen scheiterte am 1. November 2026 im
Schritt „Assemble release assets": Die Unit-Tests von
`scripts/release-assets.test.mjs` liefen im selben Schritt mit exportiertem
`RELEASE_TAG` und verglichen ihn mit der Fixture-Version `1.0.0-rc.3`; beim
rc.3-Tag war das zufällig identisch. Es wurde nichts veröffentlicht. Da das
Ruleset bestehende `v*`-Tags schützt, wurde es für das Löschen der beiden
Tags vorübergehend entfernt und ist mit denselben Regeln wieder einzurichten
([repository-protection.md](repository-protection.md)); die Tags wurden nach
der Korrektur (#291, #292) auf die neuen Commits gesetzt.

Der Kandidat **1.0.0-rc.3** ist seit dem 25. Oktober 2026 als Tag `v1.0.0-rc.3`
auf Commit `46c5aa0` veröffentlicht: Der
[Tag-Lauf 40180456687](https://github.com/lordlamer/jknowledgeroot/actions/runs/40180456687)
bestand `verify`, und nach Bestätigung der Umgebung `release` liegen beide
Images auf Docker Hub (`lordlamer/knowledgeroot:v1.0.0-rc.3`, Digest
`sha256:f9f483afc6df705927385c7a72d2d04846f0da98841a4558883c503bbbc3adff`;
`lordlamer/knowledgeroot:database-v1.0.0-rc.3`, Digest
`sha256:04634a6d57d046a25d3c65b06a994756c14a7a38d8892570454be388a7b78dfc`).
Erstmals gibt es dazu das
[GitHub-Release v1.0.0-rc.3](https://github.com/lordlamer/jknowledgeroot/releases/tag/v1.0.0-rc.3)
mit `knowledgeroot-1.0.0-rc.3.jar` (SHA-256
`47f0cf16ebe75757c7ed79b63e408a7e8ee88e0bb97e43c9e1cc2e561d1ed2c7`), `SHA256SUMS`,
Manifest und Auditberichten (R42, siehe
[GitHub-Release und JAR-Download](#github-release-und-jar-download)). Der
parallele `master`-Lauf desselben Commits hat `latest` mit einem eigenen,
abweichenden Digest veröffentlicht; beide Läufe bauen getrennt, bitgleiche
Images werden nicht behauptet. Das ist noch keine Produktionsfreigabe.

Der Kandidat **1.0.0-rc.2** ist seit dem 19. Oktober 2026 als Tag
`v1.0.0-rc.2` auf Commit `4620661` veröffentlicht: Der
[Tag-Lauf 39252289002](https://github.com/lordlamer/jknowledgeroot/actions/runs/39252289002)
bestand `verify`, und nach Bestätigung der Umgebung `release` liegen beide
Images auf Docker Hub (`lordlamer/knowledgeroot:v1.0.0-rc.2`, Digest
`sha256:133cd6896b1e74487468b3b9215f6293c253e360bccf56bb5bbf1ba7de3e2d7f`;
`lordlamer/knowledgeroot:database-v1.0.0-rc.2`, Digest
`sha256:fc7a5d37c2f55b706fca664e454b9687b9defb7ebd7e27b54eda95cb4583f469`).
Das ist noch keine Produktionsfreigabe. Produktive Lastmessung und die Abnahme
der tatsächlichen Betriebsumgebung bleiben offen. Backup, Upgrade und Rückkehr
beschreibt [recovery.md](recovery.md).

## Artefakte zuordnen

Der Maven-Build erzeugt `knowledgeroot-<Version>.jar` (etwa `knowledgeroot-1.0.0-rc.3.jar`) und eingebettete Builddaten
einschließlich Version und optional übergebener Revision. Für den Build Temurin
JDK **25.0.4.1+1** verwenden und `JAVA_HOME` darauf setzen. Beispiel unter Bash:

```sh
revision=$(git rev-parse HEAD)
sh ./mvnw -B --no-transfer-progress -Dbuild.revision="$revision" clean verify
target/frontend/node/node scripts/build-container.mjs knowledgeroot:verified knowledgeroot:database-verified
target/frontend/node/node scripts/audit-image.mjs knowledgeroot:verified
target/frontend/node/node scripts/audit-image.mjs --database knowledgeroot:database-verified
target/frontend/node/node scripts/release-metadata.mjs knowledgeroot:verified knowledgeroot:database-verified --with-audits
```

`target/release-manifest.json` nennt Maven-Version, Git-Revision, Änderungen an
versionierten Dateien, JAR-SHA-256, beide Image-IDs/Basisimages, Java-Laufzeit,
MariaDB-Serverversion und die installierten glibc-Versionen. Die beiden Images
müssen dieselbe Projektversion und Git-Revision tragen. Fehlende Laufzeitkorrekturen
brechen die Prüfung ab; alte Manifeste werden vor Build/Validierung entfernt.
Die eingebettete JAR-Version und -Revision müssen bereits vor dem Containerbuild
mit POM und aktuellem Commit übereinstimmen. Ein altes JAR lässt sich dadurch
nicht mit neuen Image-Labels als aktueller Build ausgeben.

Der Buildhelfer erzeugt zunächst ein vorläufiges Manifest mit
`auditsVerified: false`. Erst der abschließende Aufruf mit `--with-audits` prüft
beide vollständigen OS-Scanberichte gegen die jeweiligen Images: Image-ID,
Dateisystemschichten, Labels, festgelegter Scanner und Berichtsprüfsummen müssen
übereinstimmen. Die Schweregradregel wird aus den Rohberichten erneut ausgewertet;
abweichende Zusammenfassungen werden abgelehnt. Das abschließende Manifest enthält
`auditsVerified: true` sowie SHA-256-Werte beider Berichte und Zusammenfassungen.
Bei gesetztem `RELEASE_TAG` sind diese Prüfungen auch ohne Zusatzoption zwingend.
Die CI führt sie nach den Scans und vor dem gemeinsamen Imageexport aus.

Unter Windows kann
`target/frontend/node/node.exe` verwendet werden. Lokale Arbeitskopien mit Änderungen
sind als solche erkennbar und keine Release-Artefakte. Ohne `build.revision` tragen
die JAR-Builddaten `unknown`; der Containerbuild lehnt solche Artefakte ab.

Diese Zuordnung verhindert verwechselte oder widersprüchliche Nachweise. Sie ist
keine signierte Herkunftsbescheinigung und keine automatische Betriebsfreigabe.
Ein älterer Scan desselben Images wird dadurch nicht aktualisiert; vor der Freigabe
die oben genannten Scans erneut ausführen und ihre Datenbankstände mit archivieren.

Die festgelegte Maven-Ausgabezeit reduziert zeitbedingte Archivunterschiede. Eine
garantierte bitgleiche Reproduktion über beliebige Betriebssysteme oder JDK-Builds
wird damit nicht behauptet. Maßgeblich sind Prüfsummen der tatsächlich getesteten
Artefakte. Die CI veröffentlicht exakt die beiden geprüften Images aus ihrem
gemeinsamen Artefakt; sie baut sie im Publish-Job nicht erneut. Im vorhandenen
Repository `lordlamer/knowledgeroot` heißen die Tags für die Anwendung
`v1.0.0-rc.2` beziehungsweise `sha-<Commit>` und für die Datenbank
`database-v1.0.0-rc.2` beziehungsweise `database-sha-<Commit>`. Das sind vorbereitete
Namenskonventionen; seit dem 19. Oktober 2026 sind sie für 1.0.0-rc.2 belegt.
Unabhängig davon veröffentlicht jeder grüne Lauf auf `master` automatisch
`latest` und `database-latest` (seit 23. Oktober 2026): den letzten gemergten
Stand, ohne Freigabe und ohne Betriebsabnahme. Für das Deployment beide
Registry-Digests festhalten und explizit als `KR_APP_IMAGE` und `KR_DB_IMAGE` setzen.

## GitHub-Release und JAR-Download

Die geprüfte JAR ist ab `v1.0.0-rc.3` ohne Docker erhältlich. Workflow-Artefakte
sind dafür ungeeignet: Sie verlangen eine GitHub-Anmeldung, haben keine stabile
Adresse und laufen nach drei Tagen ab. Stattdessen legt der Tag-Publish-Job nach
dem Registry-Push ein GitHub-Release zum Tag an:

1. Im Verify-Job stellt `scripts/release-assets.mjs assemble` aus dem endgültigen
   Manifest die Assets unter `target/release-assets/` zusammen: die JAR,
   `release-manifest.json`, `dependency-audit.json`, beide OS-Scan-Zusammenfassungen
   und `SHA256SUMS` im Format von `sha256sum`. Die JAR-Prüfsumme muss dem
   Manifest entsprechen; ein veränderter Arbeitsbaum, ungeprüfte Audits oder ein
   abweichender Tag brechen den Schritt ab. Bei Tags wird das Verzeichnis als
   Artefakt `release-assets` (drei Tage) gesichert.
2. Der Publish-Job lädt dieses Artefakt und erzeugt nach dem Push mit
   `gh release create --verify-tag` das Release. Die Notizen nennen JAR-Prüfsumme,
   beide Registry-Digests, Git-Revision und Laufzeiten; GitHub ergänzt die
   automatisch generierten Änderungshinweise. Tags mit Vorabversion wie
   `v1.0.0-rc.3` werden als Pre-Release markiert. Existiert das Release bereits,
   werden nur die Assets ersetzt (`--clobber`), damit ein wiederholter Lauf keine
   Dubletten anlegt. Dafür besitzt ausschließlich dieser Job `contents: write`.

Download und Prüfung, beispielsweise für `v1.0.0-rc.3`:

```sh
base=https://github.com/lordlamer/jknowledgeroot/releases/download/v1.0.0-rc.3
curl -fsSLO "$base/knowledgeroot-1.0.0-rc.3.jar"
curl -fsSLO "$base/SHA256SUMS"
sha256sum -c --ignore-missing SHA256SUMS
```

Die Prüfsumme belegt die Übereinstimmung mit dem in der CI geprüften Build;
eine Signatur der Assets gibt es nicht. Die JAR benötigt Java 25 und eine
erreichbare MariaDB mit der Konfiguration aus [installation.md](installation.md)
und [production.md](production.md); das Container-Image bleibt der empfohlene Weg.

## Freigabeschritte

1. Sauberen Release-Commit auf `master` oder dem Wartungsbranch `release/1.0`
   vorbereiten; Korrekturen für eine veröffentlichte 1.0.x-Linie werden auf
   `master` entwickelt und per Backport auf `release/1.0` übernommen, der Tag
   entsteht dort. Kandidatenversion in der POM
   und die Standardlabels beider Dockerfiles gemeinsam pflegen. Bei einem Versionswechsel alte
   JARs durch `clean` entfernen, damit das Docker-COPY eindeutig bleibt.
2. Gesamten Maven-Testlauf, Containerstart und Backup-/Upgrade-/Rollbackprüfung
   sowie den [HTTPS-Proxytest](proxy-testing.md) bestehen lassen. Vor der Freigabe die Java-/Datenbank-OS-Korrekturen aus
   [R19](roadmap.md#r19--java-wartungsrelease-und-verfügbare-datenbank-os-fixes-übernehmen)
   abschließen. Dependency-Baum und OSV-Bericht archivieren. Der Workflow führt
   den vorhandenen Scanner nun aus und stoppt bei Funden oder unvollständiger
   Prüfung. OSV erfasst Maven-/npm-Pakete; der zusätzliche
   [OS-Imagescan](image-security.md) prüft Betriebssystempakete im App-Container
   und im gepinnten Produktions-Datenbankimage.
   Auf `master` aktualisiert der nachgelagerte Job `dependency-graph` außerdem
   GitHubs Maven-Abhängigkeiten aus genau diesem geprüften Build. Sein Artefakt
   `verified-dependencies` enthält Baum, Snapshot und OSV-Bericht (14 Tage).
   Vor der Freigabe auch diesen Job und die verbleibenden Dependabot-Meldungen
   prüfen. Bei einer übersprungenen Übermittlung wegen eines neueren Commits
   zählt der nachfolgende Lauf für den aktuellen Hauptbranch. Pull Requests und
   Tags übermitteln keinen Snapshot. Die Kennungen `build` und
   `maven-dependency-tree-action` sind absichtlich mit der früheren Quelle
   identisch; eine Umbenennung kann alte Abhängigkeiten im Graphen zurücklassen.
   Verbleibende Funde, Datenbankserver-/JRE-Laufzeit, Proxyimages und organisationsspezifische
   Release-Regeln sind gesondert zu bewerten.
3. In der Zielumgebung TLS/Proxy, Rechte, Last und Loginquoten, Speicher-/Backupplatz,
   externe Alarmierung und Restore-Zeiten prüfen. Repräsentative eigene Altinhalte
   im Editor kontrollieren. Versionskonflikte und Wiederherstellung gemäß
   [page-history.md](page-history.md) auch mit eigenen Arbeitsabläufen abnehmen.
   Dafür das [Abnahmeprotokoll](operational-acceptance.md) ausfüllen und archivieren.
   Passwortwechsel mit mehreren Sitzungen, Verschieben einschließlich vererbter
   Freigaben und Versionsvergleiche gemäß [product-functions.md](product-functions.md)
   gehören ebenfalls zur Abnahme; diese Funktionen sind seit R23–R25 enthalten.
4. Repository-Schutz gemäß [repository-protection.md](repository-protection.md)
   prüfen: Rulesets gegen Umschreiben von `master` und bestehenden `v*`-Tags
   sowie PR-Pflicht mit erfolgreichem `verify` sind aktiv. Eine manuelle
   Release-Bestätigung gibt es seit R43 nicht mehr: Der Push des Tags ist die
   Freigabe, der Publish-Job startet direkt nach erfolgreichem `verify`.
   Deshalb den passenden Tag, beispielsweise `v1.0.0-rc.3`, erst nach
   abgeschlossener Abnahme erstellen. Ein abweichender Tag und eine veränderte
   Arbeitskopie werden bei der Artefaktprüfung abgelehnt; ein veröffentlichter
   Tag lässt sich nicht mehr verschieben oder löschen. Ein Kandidat ist kein
   endgültiges `v1.0.0`-Release.
5. Beide Images, Release-Manifest, Scanberichte und Betriebsnachweise dauerhaft archivieren.
   Die dreitägige CI-Artefaktaufbewahrung ist kein Release-Archiv; das GitHub-Release
   hält ab `v1.0.0-rc.3` JAR, Manifest und Auditberichte dauerhaft vor, die
   Images selbst liegen nur in der Registry. Den veröffentlichten
   Registry-Digest zusätzlich festhalten und im Deployment referenzieren.

Die automatisierte Prüfung kann lokale und technische Nachweise liefern. Domain,
Registry-Veröffentlichung, externe Freigaben und betriebliche Schwellenwerte werden
durch diesen Arbeitsstand nicht stellvertretend eingerichtet.
