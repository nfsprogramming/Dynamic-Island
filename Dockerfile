# syntax=docker/Dockerfile:1
#
# APK build environment for Dynamic Island (Flutter + native Kotlin overlay app).
#
# Why an APK builder and not a server: this project is an Android-only app.
# There is no backend, no Flutter web target (the overlay is native Android
# WindowManager code), so the only artifact worth containerising is the
# release APK build itself. This image lets anyone produce a reproducible
# release APK with Docker alone and zero local installs.
#
# The base image is pinned by digest (never :latest). It ships the Flutter SDK,
# the Android SDK and JDK 17 required by android/settings.gradle.kts.
ARG FLUTTER_IMAGE=ghcr.io/cirruslabs/flutter@sha256:217a3d81b124f3fab82b24633bf66b256cc74528b894e7f17103f70150232077

FROM ${FLUTTER_IMAGE} AS build

# Keep package caches inside the container paths that docker-compose mounts as
# named volumes, so repeated builds reuse the pub + gradle downloads.
ENV PUB_CACHE=/pub-cache \
    GRADLE_USER_HOME=/gradle-home \
    PUB_HOSTED_URL=https://pub.dev

# Run every build step as an unprivileged user. The Flutter/Android SDKs stay
# read-only for this account; only the cache and output dirs are writable.
RUN useradd --create-home --uid 10001 builder \
    && mkdir -p /pub-cache /gradle-home /output \
    && chown -R builder:builder /pub-cache /gradle-home /output
USER builder
WORKDIR /src

# Dependency layer: cached as long as pubspec.yaml/pubspec.lock are unchanged.
COPY --chown=builder:builder pubspec.yaml pubspec.lock ./
RUN flutter pub get

# Source layer.
COPY --chown=builder:builder . .

ARG BUILD_NAME=1.1.0
ARG BUILD_NUMBER=2

# Release APK is unsigned by design (see README "Release signing"). No
# keystores or credentials exist inside this image.
RUN flutter build apk --release \
        --build-name=${BUILD_NAME} \
        --build-number=${BUILD_NUMBER} \
    && cp build/app/outputs/flutter-apk/app-release.apk \
           /output/DynamicIsland-v${BUILD_NAME}-release-unsigned.apk \
    && cd /output \
    && sha256sum DynamicIsland-v${BUILD_NAME}-release-unsigned.apk > checksums.txt

# The artifact is exported through the /output volume mount, so there is no
# second runtime stage: the APK never runs inside Docker (it runs on Android).
