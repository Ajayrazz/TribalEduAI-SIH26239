# ADR 0004 — S3-compatible storage; RustFS locally
**Status:** Accepted (D-031). **Date:** 2026-11-28
**Context:** The plan named MinIO. MinIO community Docker images are no longer published (the `minio/minio` and `minio/mc` repositories list no tags).
**Decision:** The code uses only the AWS S3 SDK (path-style, endpoint override). Locally we run `rustfs/rustfs` (Apache-2.0, S3-compatible).
The API creates its private bucket at startup, because no `mc` client is available.
**Consequences:** Any S3-compatible store (a government cloud object store, Ceph RGW, SeaweedFS) can replace it by configuration.
