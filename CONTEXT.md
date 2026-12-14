# The Last Java Engineer

> 中文版本：[CONTEXT.zh-CN.md](CONTEXT.zh-CN.md)

An umbrella project for preserving traditional Java backend engineering through a reusable framework, reproducible production cases, a structured knowledge archive, and engineering guidance.

## Language

**The Last Java Engineer**:
The canonical name of the umbrella project that preserves traditional Java backend engineering.
_Avoid_: Java Legacy Project

**Legacy Baseline**:
The fixed Java 8 and Spring Boot 2.7.18 compatibility target for all project artifacts.
_Avoid_: Latest Java, supported platform

**Java Legacy Framework**:
The first-class subproject that provides reusable Java engineering components.
_Avoid_: The framework, the project

**Production Lab**:
The first-class subproject that contains reproducible production failure cases and their resolutions.
_Avoid_: Production practice, incident collection

**Java Knowledge Archive**:
The first-class subproject that organizes Java technical knowledge by principles and evidence.
_Avoid_: Interview notes, study notes

**Engineering Handbook**:
The first-class subproject that records engineering standards, methods, and workflow guidance.
_Avoid_: Docs, guidelines

**ApiResponse**:
The canonical response envelope for HTTP API outcomes.
_Avoid_: Result, R, response wrapper

**ErrorCode**:
A user-owned provider of a stable machine-readable integer code and human-readable message for API errors.
_Avoid_: Framework error catalog, global error enum

**ApiException**:
The project exception contract that combines an ErrorCode with an explicit outcome status.
_Avoid_: BusinessException, WebException

**ErrorCodeResolver**:
A user-overridable mapping from framework-thrown exceptions to an ErrorCode.
_Avoid_: Global exception enum, error dictionary

**TraceId**:
The request correlation identifier shared by the response body, response metadata, and logging context.
_Avoid_: Request number, transaction ID

**Response Mode**:
The configured behavior of starter-web's response integration: `OFF`, `STANDARD`, or `FIXED_200`.
_Avoid_: Response switch, enabled flag

**SkipApiResponse**:
A class or method marker that excludes a controller endpoint from automatic success-response wrapping without disabling error conversion.
_Avoid_: RawResponse, IgnoreAdvice
