# Keep error vocabulary user-owned

> 中文版本：[0005-error-vocabulary-is-user-owned.zh-CN.md](0005-error-vocabulary-is-user-owned.zh-CN.md)

The `ApiResponse` wire fields are an integer `code` and a string `message`, but the framework does not define error code values or a global error catalog. Consumers provide enums or configured mappings through the `ErrorCode` interface, keeping client parsing stable while leaving domain vocabulary under application ownership.

`ErrorCode` remains free of HTTP semantics. `ApiException` combines an error code with an explicit outcome status, while `common-exception` avoids depending on Spring Web and `starter-web` performs the HTTP mapping.

An `ErrorCodeResolver` maps framework-thrown exceptions, such as validation failures, to application-owned error codes. Application mappings take priority; a minimal framework fallback exists only to preserve the response contract.

When no application mapping exists, the fallback code is the integer HTTP status and the message is a configurable generic description. Raw exception messages and stack traces are not exposed to clients.
