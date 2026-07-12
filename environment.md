# Environment record

The deterministic unit tests and source audit were verified on the following environment:

- Operating system: Windows 11 amd64
- Java: 17.0.16
- Maven: 3.6.3
- Node.js: 22.22.0
- npm: 10.9.4

The prototype experiments were originally run in May and June 2026 on a Windows host with local Spring Boot clients and a virtual-machine deployment of FISCO BCOS 2.x, WeBASE-Front, IPFS Kubo, and MySQL. Exact patch versions of the infrastructure services were not preserved in the original logs. The article therefore reports the measurements as prototype-environment observations rather than portable performance guarantees.

Smart contracts declare Solidity `0.4.25` and `ABIEncoderV2`. Reproducing researchers should use a compiler compatible with that pragma and record their exact compiler build and generated artifact hashes.

