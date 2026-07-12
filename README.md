# Supplementary Software and Data

This package accompanies the manuscript "A Consortium-Blockchain Prototype for Payment-Gated Digital Copyright Licensing and Transfer."

## Contents

- `contracts/`: Solidity 0.4.25 contracts for copyright registration, licensing, transfer, and version records.
- `backend/`: Spring Boot source code, configuration template, Maven build file, and test source.
- `frontend/`: Vue user-client source and package manifests.
- `admin/`: Vue administrative-client source and package manifests.
- `tools/`: sanitized benchmark scripts for the reported prototype evaluation.
- `data/`: case-level manual functional-test records and de-identified benchmark summaries.
- `environment.md`: recorded toolchain versions and infrastructure-version limitations.
- `manifest-sha256.txt`: SHA-256 checksums for the release files.

## Security and privacy exclusions

The package intentionally excludes production or sandbox credentials, private keys, live configuration files, local database contents, uploaded works, captured third-party web pages, generated certificates, browser profiles, build outputs, dependency directories, optional Adobe CEP integration files, and unused third-party brand assets. The Adobe integrations are not required to reproduce the payment, contract, hashing, or benchmark results reported in the manuscript.

## Reproduction notes

1. Install Java 17 or a compatible JDK, Maven, Node.js, MySQL, IPFS Kubo, and FISCO BCOS 2.x with WeBASE-Front if the blockchain integration is required.
2. Copy `backend/src/main/resources/application.example.yml` to a local, untracked configuration file and supply environment variables for database, JWT, IPFS, FISCO BCOS, and Alipay Sandbox settings.
3. Run the released unit tests with `mvn -Dtest=AuditAspectUnitTest,HashAndPHashUnitTest test` from the backend directory. The suite contains one audit-log redaction regression test and seven deterministic hashing tests.
4. The API and read-only chain-query benchmark scripts require a locally running test deployment and disposable test accounts. Supply credentials and deployment addresses through parameters or environment variables.

The package is released under the MIT License for research verification and reuse. The accompanying manuscript reports aggregate prototype measurements; per-request raw latency logs were not preserved for the original runs.
