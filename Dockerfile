FROM eclipse-temurin:25.0.4.1_1-jre-noble@sha256:ce8543ddd3070ccbeaac2106a74c9387ddeb8d47a1c43348345715c1ef245c7f
# The pinned Temurin digest (17 October 2026) ships JRE 25.0.4.1+1.
# Ubuntu security fixes reach the image with every build: the base digest stays pinned, but
# all pending updates from the Ubuntu archive are applied on top (roadmap 1.3). Only the Ubuntu
# sources are read, so packages from other vendor repositories keep the versions of the base image.
# The container audit lists every installed package version as release evidence.
RUN export DEBIAN_FRONTEND=noninteractive && apt-get update -o Dir::Etc::SourceList=/etc/apt/sources.list.d/ubuntu.sources -o Dir::Etc::SourceParts=- \
    && apt-get upgrade -y --no-install-recommends \
        -o Dir::Etc::SourceList=/etc/apt/sources.list.d/ubuntu.sources -o Dir::Etc::SourceParts=- \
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
