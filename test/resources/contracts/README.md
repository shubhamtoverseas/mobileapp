# API contract fixtures (AN-23)

Captured PHP mobile-api response bodies, used by `ai.maidmatch.contract.ApiContractTest` to detect
contract drift the lenient production parser (`JsonUtil`) would otherwise swallow silently.

## How it works

Production parsing is lenient on purpose (`ignoreUnknownKeys = true`, `isLenient = true`) so the app
never crashes when the server adds/renames a field. The trade-off is that drift is invisible.
`ContractJson.strict` re-parses these fixtures with the forgiving flags flipped off, so an
unknown/renamed key, a type change, or an unexpected null fails the build instead.

## Adding a fixture

1. Capture a **real** response body for the endpoint (network proxy, logs, or Postman against
   `https://mobileapi.maidmatch.ai/`). Do not hand-write it — the value is in matching the server.
2. Strip any secrets/PII (tokens, phone numbers, addresses).
3. Save it here as `<endpoint>_response.json`.
4. In `ApiContractTest`, add:
   ```kotlin
   assertNoContractDrift<JsonObjectResponse<LoginResponse>>("contracts/<endpoint>_response.json")
   ```
   naming the exact wrapper + model the app decodes that endpoint into.

## Running

```
./gradlew testStagingDebugUnitTest --tests ai.maidmatch.contract.ApiContractTest
```

A failure means the captured contract no longer matches the model: either update the model (and
re-capture the fixture) for an intentional server change, or treat it as a regression.
