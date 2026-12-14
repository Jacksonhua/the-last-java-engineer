# Preserve HTTP semantics within an optional response envelope

> 中文版本：[0004-http-semantics-with-optional-envelope.zh-CN.md](0004-http-semantics-with-optional-envelope.zh-CN.md)

HTTP status codes remain meaningful by default, and API outcomes may use a unified `ApiResponse<T>` body. Explicitly adding `starter-web` is the opt-in for its opinionated response integration, which is controlled by one `Response Mode`: `STANDARD`, `FIXED_200`, or `OFF`. The default is `STANDARD`, which enables the response envelope, exception conversion, and trace propagation while preserving the actual HTTP status.

`FIXED_200` applies only to controller responses and API exceptions handled by the starter. Unhandled exceptions, authentication failures, container-level 404 responses, and protocol errors retain their real status so monitoring and gateways do not treat infrastructure failures as success. `OFF` makes the auto-configuration leave existing controllers and exception handling untouched.

Normal JSON controller results are wrapped unless they already contain an `ApiResponse`, use `ResponseEntity`, or are binary or streaming content. A method-level `@SkipApiResponse` overrides class-level use and bypasses only success-response wrapping; error conversion remains active.
