# Abhängigkeiten und Sicherheitsprüfung

Stand: 12. September 2026, Roadmap R08. Dieser Stand ist noch nicht zur Produktion freigegeben.

## Spring-Boot-Migration

Die Anwendung verwendet Spring Boot **4.2.0**, Java 25, Spring Framework 7.1.0,
Spring Security/Session 7.2.0/4.2.0, Hibernate 7.4.15, Jackson 3.1.8 und Liquibase 5.0.4.
Boot verwaltet die Versionen dieser Komponenten und von Lombok. HTMXs
Spring-/Thymeleaf-Integration verwendet die Boot-4-kompatible Version 5.1.0. Die
JavaScript-Bibliotheken und der Editor wurden in R08 bereinigt; siehe [editor.md](editor.md).

Seit Boot 4.2.0 gibt es keine zusätzlichen Spring-Stack-Versionsvorgaben mehr: Das
BOM verwaltet Tomcat 11.0.27, Jackson 2.21.8/3.1.8 und MariaDB Connector/J 3.5.11,
also mindestens die Stände, die das POM zuvor über `tomcat.version`,
`jackson-2-bom.version`, `jackson-bom.version` und `mariadb.version` erzwungen hat.
Die Vorgabe `tomcat.version=11.0.25` lag seit Boot 4.1.2 sogar unter dem verwalteten Stand.

Neu ist dafür `commons-codec.version=1.23.0`: Boot 4.2.0 verwaltet 1.22.1, das von
[CVE-2026-124077](https://security.snyk.io/vuln/SNYK-JAVA-COMMONSCODEC-22391319)
(HIGH, CWE-158, unzureichende Behandlung von NUL-Zeichen) betroffen ist; die
Bibliothek kommt über `io.minio:minio` 9.0.3. Korrigiert in 1.23.0. Die Vorgabe
entfernen, sobald Boots BOM mindestens diesen Stand verwaltet.

Boot 4.2.0 benennt `server.tomcat.use-relative-redirects` in
`server.tomcat.servlet.use-relative-redirects` um und ändert den Standard auf `true`:
Weiterleitungen tragen jetzt einen relativen `Location`-Header (z. B. `/login/success`),
wie es RFC 9110 erlaubt und Browser wie HTTP-Clients auflösen. Die Anwendung übernimmt
diesen Standard; hinter einem Reverse-Proxy hängt die Weiterleitung damit nicht mehr von
korrekt durchgereichten Host- und Schema-Headern ab.

Entfernt wurden Spring Session 1.3.5, ungenutztes JavaFaker samt Android-SnakeYAML,
redundante Logging-Abhängigkeiten und die alten WebJars-Locator-Varianten. Außerdem
entfallen der ungenutzte Mail-Starter und der PostgreSQL-Treiber; das tatsächlich
implementierte und getestete Datenbankschema ist MariaDB-spezifisch.
`webjars-locator-lite` übernimmt die versionslosen Ressourcenadressen.

Web MVC, Liquibase, JDBC-Sitzungen und die zugehörigen Tests verwenden die
modularen Boot-4-Starter. Tests verwenden Springs `@MockitoBean` und Jackson 3.
Jackson-Annotationen behalten den offiziellen `com.fasterxml.jackson.annotation`-Namensraum.
MinIO benötigt weiterhin Jackson 2 in dessen eigenem Namensraum; dies ist kein
zweites MVC-JSON-Backend. Legacy-Passwort- und Dateihashes verwenden JDK `HexFormat`
statt `javax.xml.bind`. Die Darstellung bleibt kompatibel: Legacy-Passworthashes
sind großgeschrieben, Dateihashes werden weiterhin kleingeschrieben gespeichert.

Das entfernte Boot-Plugin-Flag `executable` erzeugte ein eingebettetes Unix-Startskript.
Das JAR wird weiterhin mit `java -jar target/knowledgeroot-0.0.1-SNAPSHOT.jar` gestartet.
Milestone-Repositories entfallen; der Build verwendet veröffentlichte Artefakte aus Maven Central.
Die veraltete Property `spring.session.store-type` entfällt; der JDBC-Starter wählt
das Repository, Liquibase bleibt für dessen Schema zuständig.

## Sicherheitsprüfung wiederholen

Vom Repository-Verzeichnis aus mit PowerShell (Windows PowerShell oder PowerShell 7):

```powershell
.\mvnw.cmd -B --no-transfer-progress dependency:tree '-DoutputType=json' '-DoutputFile=target/dependency-tree.json'
.\scripts\audit-dependencies.ps1
```

Unter Linux/macOS den Maven-Befehl mit `sh ./mvnw` und das Skript mit `pwsh -File`
ausführen. Das Skript fragt OSV nach den aufgelösten Maven-Artefakten einschließlich
Testabhängigkeiten sowie nach den npm-Paketen der npm-WebJars und von jQuery,
Bootstrap und jsTree sowie nach den Paketen aus `frontend/package-lock.json`. Es übermittelt ausschließlich öffentliche Paketkoordinaten
und Versionen. Pagination wird berücksichtigt; Netzwerk-/Abfragefehler brechen ab.

`target/dependency-audit.json` enthält Zeitpunkt, Hashes von Dependency-Baum und Frontend-Lockfile,
Abfragen und vollständige Advisories. Exitcode 1 bedeutet vorhandene Funde oder
einen fehlgeschlagenen Lauf; nur ein vollständig erzeugter Bericht erlaubt eine
Bewertung. Funde werden nicht unterdrückt. Der Scan ist eine Prüfung bekannter
Versionsmeldungen, kein Nachweis der Ausnutzbarkeit oder vollständiger Sicherheit.
Nicht enthalten sind Container-Images, Maven-/CI-Plugins, zusätzliche CDN-Dateien
und die vollständige Analyse gebündelten JavaScripts. Diese Prüfungen bleiben
für die Release-Freigabe nötig.

## Ergebnis nach R08

Der Scan erfasst **267 Paketversionen** aus Maven und dem Frontend-Lockfile und
meldet **keine bekannten Advisories** (Exitcode 0). Die zehn Zuordnungen zu neun
Advisories aus R07 sind durch folgende Änderungen entfallen:

| Änderung | Erledigte Funde |
| --- | --- |
| HTML Sanitizer 20260313.1 | GHSA-g9gq-3pfx-2gw2; Regressionstests für ausführbares HTML und bestehende Formatierung ergänzt. |
| MinIO 9.0.3 mit Bouncy Castle 1.84 | GHSA-h7rh-xfpj-hpcm, GHSA-574f-3g2m-x479 und GHSA-c3fc-8qff-9hwx. Der Maven-Build benötigt ausdrücklich `okhttp-jvm` 5.3.2; der neue SDK-Aufruf verwendet `Long` für Streamgrößen. Echter Upload/Download geprüft. |
| CKEditor-Classic-Build und dessen WebJar-Abhängigkeiten entfernt | GHSA-rgg8-g5x8-wr9v, GHSA-jrqm-vmqc-gm93 sowie die drei lodash-es-Advisories GHSA-f23m-r3pf-42rh, GHSA-r5fr-rjxr-66jc und GHSA-xxjr-mmjv-4gpg. Tiptap 3.31.3 wird mit DOMPurify 3.4.15 aus dem Lockfile gebündelt und lokal ausgeliefert. |

Zusätzlich: Commons IO 2.22.0 und HTMX 2.0.10. Bootstrap 5.3.8 und Bootstrap Icons
1.13.1 wurden geprüft und beibehalten. HTMX bleibt auf der verwendeten 2.x-Linie;
ein Wechsel auf 4.x wäre eine eigene Schnittstellenmigration. Ungenutztes jQuery,
jsTree, Font Awesome, Mustache und Hyperscript entfallen. Die nicht vorhandene,
ungenutzte alte HTMX-Erweiterungsdatei wird nicht länger angefordert.

Der Scan unterdrückt weiterhin keine Funde. „Keine bekannten Advisories“ gilt
für die abgefragten Paketversionen zum Prüfzeitpunkt, nicht als allgemeine
Sicherheitsgarantie. Container, CI-Plugins und die Betriebs-/Releaseprüfungen aus
R12–R14 bleiben offen.

## Erneute Prüfung in R14

Am 13. September 2026 wurde der aufgelöste Abhängigkeitsbaum des Kandidaten
1.0.0-rc.1 einschließlich Actuator erneut gemeinsam mit dem Frontend-Lockfile
abgefragt: **277 Paketversionen, keine bekannten Advisories, Exitcode 0**.
Bericht: `target/dependency-audit.json`. Der GitHub-Workflow führt diesen Scan
jetzt vor jeder Veröffentlichung aus und archiviert den Bericht mit dem
Release-Nachweis. Container-OS-Pakete sind nicht Bestandteil dieser OSV-Abfrage.

Die folgenden Testgrenzen beschreiben den damaligen R08-Stand. Die inzwischen
aktiven Integrationstests, Container-/Ausfalltests und Restore-/Rollbackprüfung
sind in [monitoring.md](monitoring.md), [recovery.md](recovery.md) und der
[Roadmap](roadmap.md) festgehalten.

## Erneute Prüfung in R37

Am 18. Oktober 2026 meldete derselbe Scan für den Stand `dae3244` **16
Zuordnungen bei 282 Paketversionen**, alle zu Advisories, die nach dem
19. September veröffentlicht wurden:

| Paket | Version | Advisories | Korrektur |
|---|---|---|---|
| `com.fasterxml.jackson.core:jackson-core` | 2.21.5 | GHSA-7hhh-6rmp-j9qf, GHSA-p6pp-m3f8-5c89 | 2.21.7 |
| `com.fasterxml.jackson.core:jackson-databind` | 2.21.5 | GHSA-cxp5-3px4-pw24, GHSA-gx83-3vf8-gh7j, GHSA-q4xh-88c3-wmh7, GHSA-wjgm-6hv5-3cvf, GHSA-wv8q-qhhj-9h54 | 2.21.7 |
| `tools.jackson.core:jackson-core` | 3.1.5 | dieselben zwei Core-Advisories | 3.1.7 |
| `tools.jackson.core:jackson-databind` | 3.1.5 | dieselben fünf Databind-Advisories | 3.1.7 |
| `dompurify` (Frontend-Lockfile) | 3.4.15 | GHSA-6688-9rhm-gjv2, GHSA-p98j-92pf-mc4p | 3.4.16 |

Beide Jackson-Generationen kommen über das Boot-BOM 4.1.1 (`jackson-2-bom.version`,
`jackson-bom.version`). Das POM überschreibt sie wie bereits Tomcat auf die
jeweils neueste Patchversion derselben Minor-Linie, **2.21.8** und **3.1.8**;
mit Spring Boot 4.2.0, das diese Stände verwaltet, ist die Überschreibung entfallen.
DOMPurify steht im Lockfile auf **3.4.17**. Nach dem Update: **282
Paketversionen geprüft, null Zuordnungen, Exitcode 0**. Die beiden
DOMPurify-Advisories betreffen den Modus `IN_PLACE` und Hooks, die der Editor
nicht verwendet; die Bibliothek wird dennoch aktualisiert. Die Jackson-Funde
betreffen Parser-/Deserialisierungs-Grenzfälle; eine Erreichbarkeit über die
REST-API wurde nicht einzeln nachgewiesen, die Versionen werden vorsorglich
ersetzt. Die GitHub-Dependabot-Meldungen für `master` schließen sich erst,
wenn der Abhängigkeitsgraph nach dem Merge erneut übermittelt wurde.

## Erneute Prüfung am 23. Oktober 2026 (R41)

Der gehostete Scan meldet [GHSA-crwc-vw2r-qr6m](https://github.com/advisories/GHSA-crwc-vw2r-qr6m)
(CVE-2026-113730, veröffentlicht am 21. Oktober 2026) für `ognl:ognl 3.3.4`,
das ausschließlich transitiv über das Boot-verwaltete `org.thymeleaf:thymeleaf`
3.1.5 in den Baum kommt; die Korrektur liegt erst in OGNL 3.4.13. Die
Anwendung verwendet Thymeleafs Spring-Dialekt, der Ausdrücke ausschließlich
mit SpringEL auswertet: `SpringStandardDialect` und
`SPELVariableExpressionEvaluator` enthalten keinen OGNL-Verweis, und
`StandardDialect` erzeugt den OGNL-Evaluator nur in der von Spring
überschriebenen Methode. Das POM schließt OGNL deshalb über
`dependencyManagement` von Thymeleaf aus, statt eine für Thymeleaf 3.1 nicht
freigegebene OGNL-3.4-Linie zu erzwingen. Ergebnis: **280 Paketversionen, null
Zuordnungen, Exitcode 0**; vollständiges `clean verify` mit 302 Surefire-Tests
und dem JAR-/Chromium-Test rendert alle Templates ohne OGNL. Ein späterer
Wechsel auf den reinen `StandardDialect` ohne Spring würde OGNL wieder
benötigen.

## Erneute Prüfung am 30. Oktober 2026 (R46)

Der gehostete Scan meldet vier am 27. Oktober 2026 veröffentlichte Advisories
für Bibliotheken, die ausschließlich transitiv über `io.minio:minio 9.0.3` in
den Baum kommen: [GHSA-xxph-c9ww-hj94](https://github.com/advisories/GHSA-xxph-c9ww-hj94)
(HIGH, unkontrollierte Speicherbelegung bei der Deserialisierung) für
`com.google.guava:guava 33.6.0-jre`, Korrektur in 33.7.2, sowie
[GHSA-gwq9-9ffj-mvrv](https://github.com/advisories/GHSA-gwq9-9ffj-mvrv),
[GHSA-q233-g92q-qxp6](https://github.com/advisories/GHSA-q233-g92q-qxp6) (beide
HIGH) und [GHSA-xqrx-qh46-34m7](https://github.com/advisories/GHSA-xqrx-qh46-34m7)
(MODERATE) für `org.xerial.snappy:snappy-java 1.1.10.8` (Pufferüberlauf,
unbegrenzte Speicherbelegung und JVM-Absturz beim Entpacken), Korrektur in
1.1.10.9. Die Anwendung ruft keine der beiden Bibliotheken direkt auf; sie
dienen dem MinIO-Client. Das POM setzt über `dependencyManagement` Guava
33.7.2-jre und snappy-java 1.1.10.12 (aktuelle Linie, OSV ohne Treffer), wie
schon für BouncyCastle. Ergebnis: **280 Paketversionen, null Zuordnungen,
Exitcode 0**; die MinIO- und Dateispeichertests (`StorageDriversTest`,
`FileUploadDatabaseTest`, `FileRestControllerTest`) bestehen mit den neuen
Versionen. Die Überschreibungen entfallen, sobald eine MinIO-Version die
korrigierten Stände selbst verwaltet.

## Erneute Prüfung am 31. Oktober 2026 (R50)

Der gehostete Scan meldet vier am 30. Oktober 2026 veröffentlichte Advisories
für den von Boot verwalteten `org.mariadb.jdbc:mariadb-java-client 3.5.10`:
[GHSA-fhx5-2xqw-2cgm](https://github.com/advisories/GHSA-fhx5-2xqw-2cgm)
(MODERATE, `LOAD DATA LOCAL INFILE`-Prüfung durch Text in quotierten
Bezeichnern umgehbar, ein bösartiger Server kann Client-Dateien lesen),
[GHSA-grfq-r75j-rw9x](https://github.com/advisories/GHSA-grfq-r75j-rw9x)
(MODERATE, Server kann `character_set_results` unbemerkt umstellen),
[GHSA-h599-m3w5-9m7x](https://github.com/advisories/GHSA-h599-m3w5-9m7x)
(MODERATE, große Heap-Belegung aus serverseitig angegebenen Längen) und
[GHSA-4jq2-8v3c-97w8](https://github.com/advisories/GHSA-4jq2-8v3c-97w8)
(LOW, XA `recover()` vertraut Server-Längen). Alle setzen einen bösartigen
oder kompromittierten Datenbankserver voraus; die Anwendung spricht nur mit dem
eigenen gepinnten MariaDB-Image. Korrektur in 3.5.11, OSV ohne Treffer. Das POM
setzt die Boot-Property `mariadb.version` auf 3.5.11, wie zuvor für Tomcat und
Jackson. Ergebnis: **280 Paketversionen, null Zuordnungen, Exitcode 0**; die
Datenbanktests bestehen mit dem neuen Treiber. Mit Spring Boot 4.2.0, das
3.5.11 selbst verwaltet, ist die Überschreibung entfallen.

## Exportbibliotheken (R69)

Stand: 21. November 2026. Für den Seitenexport kamen hinzu:

| Bibliothek | Version | Lizenz | Zweck |
|---|---|---|---|
| `io.github.openhtmltopdf:openhtmltopdf-pdfbox` mit `openhtmltopdf-core`, `de.rototor.pdfbox:graphics2d` 3.0.1 und `org.apache.pdfbox:xmpbox` | 1.1.37 | LGPL 2.1 oder später (OpenHTMLtoPDF), Apache 2.0 (graphics2d, xmpbox) | PDF aus XHTML und CSS ohne Browser auf dem vorhandenen PDFBox 3.0.8; `xmpbox` ist auf dieselbe PDFBox-Version festgelegt |
| `org.apache.poi:poi-ooxml` mit `poi`, `poi-ooxml-lite`, `xmlbeans` 5.3.0, `commons-compress` 1.28.0, `commons-collections4` 4.5.0, `commons-math3` 3.6.1, `SparseBitSet` 1.3 | 5.5.1 | Apache 2.0 | Word-Dokumente (`.docx`) |
| Liberation Fonts in `src/main/resources/fonts` (Sans Regular, Bold, Italic, BoldItalic; Mono Regular) | 2.1.5 | SIL Open Font License 1.1, Text in `LICENSE-Liberation.txt` daneben | Eingebettete Schrift im PDF |

OpenHTMLtoPDF wird unverändert als Maven-Abhängigkeit eingebunden; die LGPL
gilt für die Bibliothek und verlangt keine Änderung der BSD-2-Clause-Lizenz
des Projekts. `log4j-api` war über Boots `log4j-to-slf4j` bereits im
Klassenpfad. Die Imageprüfung der CI läuft über den PR von R69.

## Testgrenzen bei R08

Der vorhandene Testsatz prüft nach der Migration weiterhin Login, Rechte,
Passwortmigration, parallele Login-Quoten und Datenbank-Upgrades. Der neue
`ApplicationSmokeIT` startet das fertig gebaute JAR in separaten Java-Prozessen
mit echtem HTTP-Server und isolierten MariaDB-/S3-Containern. Failsafe führt
ihn bei `verify` nach dem Packaging aus. Er prüft Thymeleaf, versionslose WebJars,
Formularlogin mit CSRF, die Admin-API über JPA, Passwortausblendung und JDBC-Sitzungen
über einen Neustart ohne erneute Bootstrap-Zugangsdaten sowie Logout.

Der Test nutzte eine festgelegte ältere MinIO-Version als Kompatibilitätsfixture
(seit R37 RustFS, siehe [storage.md](storage.md)),
nicht als Empfehlung für den Produktionsbetrieb. Er umfasst auch die
Browser-/Upload-/Downloadprüfung aus R08. Vollständige Storage-Grenzfälle, weitere
Browser, Container- und Restoretests bleiben in R11–R14. Die zwei bereits
deaktivierten Integrationstestklassen bleiben R13.
Ein gemischter Betrieb alter und neuer Anwendungsversionen ist nicht nachgewiesen.

## Quellen

- [Spring Boot 4.1.1 Release](https://spring.io/blog/2026/08/20/spring-boot-4-1-1-available-now/)
- [Offizieller Boot-4-Migrationsleitfaden](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- [HTMX-Kompatibilität](https://github.com/wimdeblauwe/htmx-spring-boot#spring-boot-compatibility)
- [Tomcat-11-Sicherheitskorrekturen](https://tomcat.apache.org/security-11.html)
- [OSV-Abfragen und Pagination](https://google.github.io/osv.dev/post-v1-querybatch/)
