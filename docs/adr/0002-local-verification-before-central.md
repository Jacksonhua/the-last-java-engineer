# Verify locally before publishing to Maven Central

> 中文版本：[0002-local-verification-before-central.zh-CN.md](0002-local-verification-before-central.zh-CN.md)

Phase 0 verifies clean builds and local installation only. Public artifacts will target Maven Central after the framework API and release automation stabilize, keeping the foundation independent from signing, credentials, and publishing workflows. GitHub Packages may be used for snapshot distribution but will not be the only public channel.
