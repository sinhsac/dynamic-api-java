# Changelog

## v1.0.0 (2026-12-08)

- Initial release of `io.github.sinhsac:dynamic-api-java` (Java 11+, built-in `java.net.http.HttpClient` + Gson).
- Supports JWT Auth, fluent `collection(schema)` CRUD, bulk import/delete, Multi-Project Workspaces (`X-Project-Id`), Public Analytics (`track`, auto-chunked `batch`, `pixelUrl`), Headless CMS Read (`cmsList`, `cmsGet`), Hosted Forms, Projects, Schemas, API Keys, Webhooks & Plans.
- Automatic exponential-backoff retry on transient `429`/`502`/`503`/`504` errors and typed `DynamicApiException`.
- GitHub Actions CI (JDK 17 & 21) and automated Maven GitHub Packages + GitHub Release JAR workflow.
