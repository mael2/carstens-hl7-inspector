# In Memory of Carsten Rambow. A great developer and colleague. May he rest in peace.

## I'm not a developer, but with the help of AI, his legacy will live on.

# Carsten's HL7 Inspector

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://docs.aws.amazon.com/corretto/latest/corretto-21-ug/what-is-corretto-21.html)
[![Version](https://img.shields.io/badge/version-3.0-informational.svg)](https://github.com/mael2/carstens-hl7-inspector)

Copyright (c) 2000-present Carsten Rambow
Original Source Code: https://bitbucket.org/crambow/hl7inspector/src/master/

## What is Carsten's HL7 Inspector?

Carsten's HL7 Inspector is an open source desktop tool for integrating HL7 Version 2 in a health care environment.
It helps minimize the time needed to tune HL7 communication between systems such as HIS and RIS by analyzing and validating HL7 messages.

Current development line: **3.0** (Java 21 / Amazon Corretto, UI based on FlatLaf).

Repository: [https://github.com/mael2/carstens-hl7-inspector](https://github.com/mael2/carstens-hl7-inspector)

### Features

* Parsing of HL7 messages
* Sending/receiving of messages on IP sockets (Including TLS)
* Reading of HL7 messages from (compressed) text/log files
* Simple message editor
* Full Unicode support
* Simple message validation support

### Release Notes

Release notes can be read [here](release-notes.md).

## License

Carsten's HL7 Inspector is distributed under the GNU General Public License, Version 3.0 (GPLv3). For license terms, see [COPYING](COPYING).

## Prebuilt binaries and setups

Prebuilt binaries and installers are intended to be published on the
[GitHub Releases](https://github.com/mael2/carstens-hl7-inspector/releases) page when available.

Windows distributions (setup / portable) embed an Amazon Corretto 21 runtime, so a separate Java installation is not required to run those packages.

A Chocolatey package named `hl7inspector` was previously published for Windows. Prefer GitHub Releases for current 3.0 builds.

## Requirements to build from source

* JDK 21 (Amazon Corretto 21 recommended; project target is Java 21)
* Maven 3.9+ (or use the included Maven Wrapper `mvnw` / `mvnw.cmd`)

## How to compile only the source code

```
> git clone https://github.com/mael2/carstens-hl7-inspector.git
> cd carstens-hl7-inspector
> mvnw clean install
```

### How to build Windows setup

```
> git clone https://github.com/mael2/carstens-hl7-inspector.git
> cd carstens-hl7-inspector
> mvnw clean install -P windows-setup
```

### How to build Windows portable

```
> git clone https://github.com/mael2/carstens-hl7-inspector.git
> cd carstens-hl7-inspector
> mvnw clean install -P windows-portable
```

### How to build Linux x64 binaries

```
> git clone https://github.com/mael2/carstens-hl7-inspector.git
> cd carstens-hl7-inspector
> mvnw clean install -P linux-distribution
```

### How to build macOS binaries

Works on macOS and Linux hosts. Maven profile id: `macos-x86-setup`.

```
> git clone https://github.com/mael2/carstens-hl7-inspector.git
> cd carstens-hl7-inspector
> mvnw clean install -P macos-x86-setup
```

## Contribution

### Git branches

* `main` is the primary branch on GitHub
* Feature / migration work may live on dedicated branches (for example `cursor/java21-migration`)
* Each released minor version may keep its own support branch; only the latest is expected to receive bug fixes
* Branch `develop` is deprecated
