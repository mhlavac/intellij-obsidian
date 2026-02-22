# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is an IntelliJ Platform plugin project built using the [IntelliJ Platform Plugin Template](https://github.com/JetBrains/intellij-platform-plugin-template). The plugin is currently in early development (v0.0.1) and contains scaffold code that needs to be replaced with actual implementation.

**Plugin Details:**
- Plugin ID: `com.github.mhlavac.obsidianbridge`
- Package: `com.github.mhlavac.obsidianbridge`
- Platform: IntelliJ IDEA Community Edition (IC) 2024.3.6
- Language: Kotlin with JVM toolchain 21
- Build System: Gradle 9.0.0 with Kotlin DSL

## Common Development Commands

### Building and Running
```bash
# Build the plugin (creates ZIP in build/distributions/)
./gradlew buildPlugin

# Run IDE with plugin loaded for testing
./gradlew runIde

# Run IDE for UI tests (with robot server)
./gradlew runIdeForUiTests

# Build searchable options index
./gradlew buildSearchableOptions
```

### Testing
```bash
# Run all tests and checks
./gradlew check

# Run tests only
./gradlew test

# Generate code coverage reports (Kover)
./gradlew koverHtmlReport  # HTML report in build/reports/kover/html/
./gradlew koverXmlReport   # XML report for CI
```

### Verification and Quality
```bash
# Run IntelliJ Plugin Verifier (checks compatibility)
./gradlew verifyPlugin

# Validate plugin project configuration
./gradlew verifyPluginProjectConfiguration

# Validate plugin structure and descriptors
./gradlew verifyPluginStructure

# Run Qodana code inspections
./gradlew qodanaScan
```

### Publishing
```bash
# Sign the plugin (requires env vars: CERTIFICATE_CHAIN, PRIVATE_KEY, PRIVATE_KEY_PASSWORD)
./gradlew signPlugin

# Publish to JetBrains Marketplace (requires PUBLISH_TOKEN)
./gradlew publishPlugin
```

### Changelog Management
```bash
# Get unreleased changes from CHANGELOG.md
./gradlew getChangelog --unreleased --no-header

# Update CHANGELOG.md after release
./gradlew patchChangelog
```

## Architecture

### Plugin Components

The plugin uses standard IntelliJ Platform extension points:

**Tool Window** (`MyToolWindowFactory`):
- Registered in `plugin.xml` as extension point `com.intellij.toolWindow`
- Creates a custom tool window with UI components
- Located at: `src/main/kotlin/com/github/mhlavac/obsidianbridge/toolWindow/`

**Project Service** (`MyProjectService`):
- Annotated with `@Service(Service.Level.PROJECT)`
- Accessed via `project.service<MyProjectService>()`
- Located at: `src/main/kotlin/com/github/mhlavac/obsidianbridge/services/`

**Startup Activity** (`MyProjectActivity`):
- Implements `ProjectActivity` for actions on project startup
- Registered in `plugin.xml` as `postStartupActivity`
- Located at: `src/main/kotlin/com/github/mhlavac/obsidianbridge/startup/`

**Resource Bundles**:
- Messages defined in `src/main/resources/messages/ObsidianBridgeBundle.properties`
- Accessed via `ObsidianBridgeBundle.kt` wrapper class

### Key Configuration Files

**plugin.xml** (`src/main/resources/META-INF/plugin.xml`):
- Defines plugin metadata (id, name, vendor)
- Declares dependencies on platform modules
- Registers extension points and actions
- Plugin description is extracted from README.md during build (between `<!-- Plugin description -->` markers)

**gradle.properties**:
- Controls platform version: `platformType = IC`, `platformVersion = 2024.3.6`
- Minimum supported build: `pluginSinceBuild = 243`
- Plugin dependencies: `platformPlugins`, `platformBundledPlugins`, `platformBundledModules`

**build.gradle.kts**:
- Uses IntelliJ Platform Gradle Plugin with modern Kotlin DSL
- Automatically patches plugin.xml with version and changelog notes
- Supports plugin signing and publishing workflows
- JVM toolchain set to Java 21

### Testing Infrastructure

The project uses IntelliJ's test framework (`BasePlatformTestCase`):
- Test data located in: `src/test/testData/`
- Fixtures support available via `myFixture` property
- Services can be tested using `project.service<ServiceClass>()`

## Important Notes

**Current State:**
This is a template-generated project with scaffold code. The following classes contain placeholder implementations that should be removed/replaced when developing actual features:
- `MyToolWindowFactory` - sample tool window with random number button
- `MyProjectService` - sample service with getRandomNumber()
- `MyProjectActivity` - empty startup activity

**Plugin Description:**
The plugin description in README.md between `<!-- Plugin description -->` and `<!-- Plugin description end -->` markers is automatically extracted during build and inserted into the plugin's metadata. Keep this section updated.

**Changelog:**
The CHANGELOG.md follows [Keep a Changelog](https://keepachangelog.com) format. Unreleased changes are automatically used for release notes during publishing.

**Configuration Cache:**
Gradle configuration cache is enabled (`org.gradle.configuration-cache = true`). Ensure any build script changes are compatible.

**Code Coverage:**
Kover is configured to generate XML reports on check task (`onCheck = true`). Reports are used by Codecov in CI.
