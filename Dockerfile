FROM eclipse-temurin:25.0.4.1_1-jre-noble@sha256:ce8543ddd3070ccbeaac2106a74c9387ddeb8d47a1c43348345715c1ef245c7f
# The pinned Temurin digest (17 October 2026) ships JRE 25.0.4.1+1 together with the
# Ubuntu glibc 2.39-0ubuntu8.9 and openssl 3.0.13-0ubuntu3.16 fixes; the earlier
# archive download and targeted package upgrades are therefore no longer needed.
# Ubuntu CVE-2026-109518 (HIGH, apt 2.8.3): no Temurin build carries apt 2.8.4ubuntu0.1 yet.
# Ubuntu CVE-2026-136270 (HIGH, glibc 2.39-0ubuntu8.9): the pinned Temurin digest still ships it; fixed in 2.39-0ubuntu8.13.
# Ubuntu CVE-2026-150246 (HIGH, shadow login/passwd 1:4.13+dfsg1-4ubuntu3.2): fixed in 1:4.13+dfsg1-4ubuntu3.4.
# Remove this layer once a verified Temurin digest includes those versions.
RUN apt-get update && apt-get install -y --no-install-recommends --only-upgrade \
        apt=2.8.4ubuntu0.1 libapt-pkg6.0t64=2.8.4ubuntu0.1 \
        libc-bin=2.39-0ubuntu8.13 libc6=2.39-0ubuntu8.13 locales=2.39-0ubuntu8.13 \
        login=1:4.13+dfsg1-4ubuntu3.4 passwd=1:4.13+dfsg1-4ubuntu3.4 \
    && rm -rf /var/lib/apt/lists/*
RUN java -version
# Pages and attachments are rendered in the browser; the server does not render fonts.
# Remove the unused native XML parser together with its fontconfig consumers.
# Do not autoremove unrelated base-image dependencies.
RUN apt-get purge -y fontconfig libfontconfig1 libexpat1
RUN groupadd --gid 10001 knowledgeroot && useradd --uid 10001 --gid 10001 --no-create-home knowledgeroot \
    && mkdir -p /app /var/lib/knowledgeroot/files && chown -R 10001:10001 /app /var/lib/knowledgeroot
WORKDIR /app
ARG BUILD_VERSION=1.3.0-SNAPSHOT
ARG BUILD_REVISION=unknown
LABEL org.opencontainers.image.version=$BUILD_VERSION org.opencontainers.image.revision=$BUILD_REVISION
COPY --chown=10001:10001 target/*.jar /app/app.jar
COPY --chown=10001:10001 deploy/container-healthcheck.sh /app/healthcheck
ENV JAVA_VERSION=jdk-25.0.4.1+1 SPRING_PROFILES_ACTIVE=production KR_STORAGE_DRIVER=file KR_FILE_STORAGE_DIR=/var/lib/knowledgeroot/files
USER 10001:10001
EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=10s --start-period=45s --retries=3 CMD ["bash", "/app/healthcheck"]
ENTRYPOINT ["java","-jar","/app/app.jar"]
