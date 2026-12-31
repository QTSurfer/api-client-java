<h1 align="center">QTSurfer API Client · Java</h1>

<p align="center">
  <a href="https://github.com/QTSurfer/api-client-java/actions/workflows/ci.yml"><img src="https://github.com/QTSurfer/api-client-java/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#com.qtsurfer/api-client-java"><img src="https://jitpack.io/v/com.qtsurfer/api-client-java.svg" alt="JitPack"></a>
  <a href="https://qtsurfer.github.io/api-client-java/"><img src="https://img.shields.io/badge/docs-javadoc-blue" alt="Javadoc"></a>
  <img src="https://img.shields.io/badge/JDK-17%2B-blue?logo=openjdk&logoColor=white" alt="JDK 17+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" alt="License"></a>
</p>

<p align="center">
  Auto-generated Java client for the <a href="https://github.com/QTSurfer/qtsurfer-api">QTSurfer API</a>, built from the OpenAPI 3.1 spec with <a href="https://openapi-generator.tech">openapi-generator</a> and the JDK's <code>java.net.http.HttpClient</code>.
</p>

<p align="center">
  <code>com.qtsurfer:api-client-java</code>
</p>

---

Intentionally thin: one method per endpoint, 1:1 with the spec. For workflow orchestration (polling, retries, domain objects, unified errors), use [`com.qtsurfer:sdk-java`](https://github.com/QTSurfer/sdk-java).

- **Zero HTTP runtime deps** — `java.net.http.HttpClient` (JDK built-in) + Jackson for JSON.
- **Spec-driven** — generated sources fetched from [`QTSurfer/qtsurfer-api`](https://github.com/QTSurfer/qtsurfer-api) on every build.
- **JDK 17+** — modern language features, long-term support.
- **Distributed via JitPack** today; Maven Central later.

Requests whose hostname starts with the `api` or `storage` label retry once using the same hostname
suffix with a `2` appended to that label (for example, `api.qtsurfer.net` → `api2.qtsurfer.net`,
or `storage.qtsurfer.com` → `storage2.qtsurfer.com`) after a connection failure. The retry preserves
the rest of the URL, including signed storage paths and query strings. HTTP responses are returned
without failover; each subsequent request starts at the primary hostname.

## Installation

### Via JitPack

Add the JitPack repository and the dependency:

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependency>
  <groupId>com.qtsurfer</groupId>
  <artifactId>api-client-java</artifactId>
  <version>x.x.x</version>
</dependency>
```

For Gradle:

```gradle
repositories { maven { url 'https://jitpack.io' } }
dependencies { implementation 'com.qtsurfer:api-client-java:x.x.x' }
```

### Via Maven Central (future)

Once published to Central, the coordinate will be `com.qtsurfer:api-client-java:x.x.x`.

## Quick start

```java
import com.qtsurfer.api.client.api.ExchangeApi;
import com.qtsurfer.api.client.invoker.ApiClient;
import com.qtsurfer.api.client.model.Exchange;

import java.util.List;

ApiClient client = new ApiClient();
client.updateBaseUri("https://api.qtsurfer.net/v1"); // Staging beta server
client.setRequestInterceptor(builder ->
    builder.header("Authorization", "Bearer " + System.getenv("QTSURFER_TOKEN")));

ExchangeApi exchanges = new ExchangeApi(client);
List<Exchange> result = exchanges.listExchanges();
```

### API key → JWT

Every endpoint above expects a short-lived JWT in `Authorization: Bearer …`.
Exchange a long-lived API key for one via `AuthApi.authenticate()`:

```java
import com.qtsurfer.api.client.api.AuthApi;
import com.qtsurfer.api.client.invoker.ApiClient;
import com.qtsurfer.api.client.model.AuthTokenResponse;

ApiClient apikeyClient = new ApiClient();
apikeyClient.updateBaseUri("https://api.qtsurfer.net/v1");
apikeyClient.setRequestInterceptor(builder ->
    builder.header("X-API-Key", System.getenv("QTSURFER_APIKEY")));

AuthTokenResponse token = new AuthApi(apikeyClient).authenticate();
String jwt = token.getAccessToken();  // feed to a Bearer-authed ApiClient
```

`AuthApi.authenticate()` throws `ApiException` for rejected keys. `401` means a missing, unknown,
revoked or expired key; the response intentionally does not distinguish those cases. A successful
token may include `key_exp` (seconds since epoch) when the API key itself expires; the same expiry is
available as `apiKeyExpiresAt` from `AccountApi.getAccount()`. This is the API key's expiry, separate
from the token's `expires_in`. `403` with `apikey_without_scopes` means the key is valid but carries no
scopes and the deployment requires them. No token is minted: create a key with at least one
resource/action scope before retrying. Operations also return `403` with an
`InsufficientScopeError` (`code`, `message`, and required `resource:action` scope) when the key
behind the token lacks that operation's scope. Add the required scope to the key and obtain a new
token before retrying. Deserialize the token-exchange exception's response body as
`AuthTokenError` to inspect `CodeEnum.APIKEY_WITHOUT_SCOPES`.

Successful token responses carry a `scopes` object, for example `{"exchanges":["read"]}`.
A resource is listed only with at least one action; a key with no scopes has `{}` where such a
key may authenticate. This authentication requirement is separate from per-operation scope
enforcement: each protected operation returns `403 insufficient_scope` and its required grant when
the key behind the token lacks that scope.

For production use, prefer the [`com.qtsurfer:sdk-java`](https://github.com/QTSurfer/sdk-java)
`authenticate(apikey)` helper — it returns an `AuthenticatedClient` that refreshes the
JWT transparently, reads `QTSURFER_APIKEY` from the environment, and supports
pluggable token stores so callers don't reinvent that plumbing.

## API surface

| API class | Methods |
| --- | --- |
| `AuthApi` | `authenticate()` — exchange API key for a short-lived JWT |
| `AccountApi` | `listPlans(ifNoneMatch)` — read public plan limits; `getAccount()` — read account limits, including `maxSweepCartesian` and optional `apiKeyExpiresAt`; `getAccountUsage()` — read current usage |
| `ExchangeApi` | `listExchanges()`, `listInstruments(exchangeId)`, `listSegmentInstruments(exchangeId, segment)` |
| `ExchangeBinaryDownloads` | `getTickersHour(...)`, `getKlinesHour(...)` — Lastra/Parquet streams (manual; see note below) |
| `StrategyApi` | `compileStrategy(body)`, `validateStrategy(strategyId)`, `getStrategy(strategyId)`, `listStrategies(includeDeleted)`, `deleteStrategy(strategyId)`, `getStrategyCode(strategyId)` |
| `BacktestingApi` | `listBacktests`, `prepareBacktest`, `getPrepareStatus`, `executeBacktest`, `cancelBacktest`, `getBacktestResult`, `executeSweep`, `validateSweep`, `getSweepResult`, `cancelSweep`, `getSweepSensitivity`, `getSweepRunEquityCurve`, `executeSweepGroup`, `validateSweepGroup`, `getSweepGroupResult`, `cancelSweepGroup` |
| `DatasetApi` | `listDatasets(includeDeleted, collectionId)`, `moveDataset`, collection CRUD, `createDataset`, `getDataset`, `deleteDataset`, `openDatasetUpload`, `finalizeDatasetUpload`, `getDatasetUpload`, `importDataset`, `getDatasetImport` |
| `LiveExecutionApi` | `startLive` (including optional paper trading and plain stream), `attachLiveSource`, `detachLiveSource`, `getLive`, `getLiveRun`, `listLive`, `listPublicLive`, `updateLive`, `updateLiveParams`, `rotateLiveStream`, `revokeLiveStream`, `sendLiveCommand`, `stopLive`, `getLiveRunSignals` (including `instrumentId`, `kind` and `order`), `listLiveRunDeliveries`, `listLiveRunInstruments`, `listLiveRunTrades`, `getLiveRunPaper`, `getLiveRunPaperEquity`, `getLiveRunPaperSummary`, `getLiveRunPaperInstruments`, `getLiveRunPaperPnl`, `getLivePaperRunsSummary`, `getLivePaperAccounts`, `getLivePaperCurvesAcrossRuns`, `getLiveAttachmentSignals`, `deleteLiveAttachmentSignals` |
| `SignalChannelsApi` | Create and discover signal channels; publish notices; manage offers, codes and subscriptions; and inspect deliveries |

`StrategyApi.listStrategies(true)` and `DatasetApi.listDatasets(true, null)` include deleted entries, marked by `deletedAt`; the default remains active entries only. Pass a collection ID in the second argument to filter by collection, or `"none"` for root datasets. `Account.maxSweepCartesian` reports the maximum Cartesian sweep grid size. `LiveRun.reason` explains why a run failed or stopped when the service provides a reason.

### Send a command to a running strategy

`sendLiveCommand` delivers an event to a live strategy without restarting it. The strategy must implement the engine's `CommandRequestHandler`, and only the run owner can send commands. Commands are transient: they are not stored on the run and are not replayed to replicas that start later. Put state that must survive restarts in live parameters instead.

```java
import com.qtsurfer.api.client.api.LiveExecutionApi;
import com.qtsurfer.api.client.model.LiveCommandResult;
import com.qtsurfer.api.client.model.SendLiveCommandRequest;
import java.util.Map;

SendLiveCommandRequest request = new SendLiveCommandRequest()
    .command("rebalance")
    .properties(Map.of("targetWeight", 0.25));
LiveCommandResult accepted = new LiveExecutionApi(client).sendLiveCommand(runId, request);
```

The `202` response contains the command ID and effective market position. A `503` guarantees the command was not sent and can be retried; the endpoint has no idempotency key, so do not blindly retry an ambiguous network failure.

`listInstruments` and `listSegmentInstruments` return `InstrumentCatalogueResponse`: inspect
`getActualInstance()` for `InstrumentListResponse` (CEX) or `PoolListResponse` (DEX). Both carry
`data`, `meta.venueType` and HAL links; empty lists still identify their venue. `InstrumentDetail`
has required `symbol`, optional `settle` and per-type `coverage`. `PoolDetail` includes the pool
address (`id`), symbol, token addresses, fees, liquidity and USD volume. Missing prices/quote volumes
and pool creation times are absent. Pool market data is refreshed hourly. `Exchange` supplies valid
`venueType`, `segments` and `liveSegments`; a DEX source is one pool address with `type=kline`.

`DatasetImportRequest.type(CEX)` selects a `DatasetImportCexRequest` block (`exchange`, `segment=spot`,
`dataType=ticker|klines`). Managed-exchange imports and prepares accept the cadences included in the
account's plan; omission uses that plan's default. `DatasetImportCreated.getCadence()` and
`PrepareAccepted.getCadence()` report the effective cadence when known. A `402 PlanRequiredError` means
the cadence or requested data shape is not included in the plan and is not retryable. DEX imports
default to candles at the plan cadence; include `id` and `version` when requesting native per-trade
history on a plan that includes the source's native rate. Token and account `scopes` are a resource-to-actions map,
for example `{"exchanges":["read"]}`. The API enforces these scopes per operation and reports
the missing grant in a typed 403 error.

`getStrategy(...)` and `validateStrategy(...)`'s already-validated `200` response carry an optional
`links` (`StrategyLinks` → `code`: `HalLink`, `.../strategy/{strategyId}/code`) pointing at
`getStrategyCode(strategyId)`; that same endpoint's `202` (a check still pending) omits it. Following
the link can still 404 — a strategy resolved only through a shared/marketplace reference carries no
source of its own, and that reads the same as an id never registered.

For a backtest or sweep, use `new SweepBaseConfig().initialFunding(InitialFunding.of(100))`
for one amount or `InitialFunding.byCurrency(Map.of("SOL", 10, "WETH", 0.5))` for amounts per
quote currency. The same factories work with `LivePaperConfig`, which returns either shape.
Use `entryPct` for the percentage each entry locks. Requests still accept the deprecated
`percentAmountToLock` field when sent alone.

`listBacktests` pages retained execution history and returns each result's path.
`validateSweepGroup` checks the dataset and offset workload without starting it. See
the [sweep guide](https://www.qtsurfer.com/docs/developers/api/backtest_sweep) for
composite rank and individual offset reads.

`BacktestingApi.executeSweep(...)` accepts an optional `walkForward` (`WalkForwardRequest`) to run the sweep as walk-forward validation instead of a flat parameter sweep; `BacktestingApi.getSweepResult(...)` accepts an optional `ranking` query param (`plateau` default, or `raw`) controlling how its `ranked` view is ordered; `BacktestingApi.getSweepSensitivity(...)` returns marginal/heatmap aggregates over a sweep's stored rows.

`LiveExecutionApi.startLive(...)` accepts an optional `paper` configuration for simulated fills, balances and positions; this never sends orders to an exchange. `getLiveRunPaper(...)` reads account snapshots and `getLiveRunPaperEquity(...)` pages through a single curve or returns a set of curves when `instruments` is supplied. The paper read methods accept a prior ETag. With the generated client, catch `ApiException` with code 304 to reuse your cached representation. Set `output` to `mix` to include paper events in retained signals, then filter with `getLiveRunSignals(..., type: "paper", ...)`.

Set `StartLiveRequest.stream(true)` to receive a secret plain-WebSocket signal URL in the returned
`LiveRunWithStream`; `getLive(...)` returns it while the run is active. Treat that URL as a credential.
Set `StartLiveRequest.warmFrom(seconds)` only while starting a run to replay 0–3600 seconds of market
history; `0` disables warming and omitting it retains the platform's automatic warmup.
The effective value is returned as `warmFrom` on `LiveRunWithStream` and `LiveRunDetail` (it can be
absent only on historical runs). It is not a live parameter and is not present on `LiveRun` stop responses.
On a `LiveSourceRequest`, `instruments` can be omitted to use the selection declared by the compiled
strategy, or every instrument in its exchange/segment if the strategy declares none. Explicit lists
remain supported; matching is case-insensitive, and wildcard pairs such as `*/USDT` are subject to
the account plan for CEX sources. DEX sources require one EVM pool address or a case-sensitive Solana mint. Returned `LiveSource.instruments` reports the submitted list or resolved selection.
`getLiveRun(runId)` reads an owned run by canonical id with `updatedAtMs` and optional `stats`.
`rotateLiveStream(runId)` replaces the URL; `revokeLiveStream(runId)` permanently revokes it.
A compiled strategy starts directly in `LIVE` when an earlier run of the same compilation was
promoted and none of its runs was stopped for exceeding resource limits. Set
`StartLiveRequest.sandbox(true)` to repeat the trial; this is useful when debugging because recent
signal history is available over the sandbox WebSocket channel only.

Use `getLiveRunWithHttpInfo(runId, null)` to read the run and its `ETag`. Send the same tag as the
second parameter on the next call. The HTTP-info method exposes the header on 200, and the generated
transport reports 304 as `ApiException` with code 304. The SDK's conditional read represents 304
as a normal result. Signal pages may be short or empty with a continuation link. Use `order=desc`
for newest-first reads without waiting, and pause between empty polling reads.

All generated model types (`Exchange`, `InstrumentDetail`, `InstrumentListResponse`, `InstrumentCoverage`, `CoverageWindow`, `JobState`, `PrepareJobState`, `BacktestJobResult`, `ResultMap`, `ResponseError`, …) live under `com.qtsurfer.api.client.model`.

`BacktestingApi.getPrepareStatus(exchangeId, type, jobId)` returns `PrepareJobState`: the standard job status fields plus `coverageRatio`, `totalHours`, `hoursWithData`, and `hoursWithoutData` (per-hour `rationale`: `pending_conversion` / `low_activity` / `unknown`).

`ResultMap.getEquityCurve()` returns `EquityCurveResult`, not a bare point list. Its `meta` records the shape actually served; inline `ARRAY` data is in `points`, while `SHORT` data uses parallel `timestamps` and `equities` arrays. A selected sweep row can instead contain a pointer (`url`), resolved with `getSweepRunEquityCurve(...)`.

### Binary downloads (`/exchange/{ex}/tickers|klines/{base}/{quote}`)

These endpoints return raw [Lastra](https://github.com/QTSurfer/lastra-java) bytes (default) or Parquet (`format=parquet`). The auto-generated `ExchangeApi.downloadTickers` / `downloadKlines` methods are unusable for binary payloads — openapi-generator's `native` library decodes the body as UTF-8 and feeds it to Jackson, which corrupts the bytes. Use `ExchangeBinaryDownloads` instead:

```java
import com.qtsurfer.api.client.binary.ExchangeBinaryDownloads;
import com.qtsurfer.api.client.binary.ExchangeBinaryDownloads.Format;
import java.time.ZonedDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

ExchangeBinaryDownloads downloads = new ExchangeBinaryDownloads(client);
String hour = ZonedDateTime.now(ZoneOffset.UTC).minusHours(2)
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH"));
try (var in = downloads.getTickersHour("binance", "BTC", "USDT", hour)) {
    Files.copy(in, Path.of("BTC_USDT.lastra"));
}

try (var in = downloads.getKlinesHour("binance", "BTC", "USDT", hour, Format.PARQUET)) {
    // feed into Apache Parquet, DuckDB, etc.
}
```

The class reuses the `ApiClient`'s `HttpClient` and request interceptor, so any `Authorization` header set at the client level applies automatically.

Hourly downloads serve recent data. For older hours, use the dataset import endpoint when the API returns OUTSIDE_WINDOW. Use `getTickersHourWithMetadata` or
`getKlinesHourWithMetadata` when interpreting or caching the bytes: `timestampUnit()` preserves
`X-Ts-Unit: micros` for Lastra (`application/vnd.qtsurfer.lastra`); Parquet keeps millisecond
timestamps in its schema. `dataStatus()` can be `provisional`, and `dataThrough()` is the last row's
ISO-8601 UTC time. Recent hours may instead return `404 NOT_YET_AVAILABLE` with `Retry-After`.
`404 NO_DATA` identifies an empty stored hour; `503 TEMPORARILY_UNAVAILABLE` is retryable after
`Retry-After`. `400 OUTSIDE_WINDOW` carries `ResponseError.next`, a CEX dataset import of the hour.
Use a recent UTC hour (`YYYY-MM-DDTHH`) rather than copying an example's calendar date.

## Configuring the client

`ApiClient` exposes the underlying `HttpClient.Builder` and an `ObjectMapper`, plus hooks for request/response interceptors.

```java
client.updateBaseUri("https://api.qtsurfer.net/v1");

client.setRequestInterceptor(builder ->
    builder.header("Authorization", "Bearer " + token)
           .header("X-Request-Id", UUID.randomUUID().toString()));

client.setResponseInterceptor(response ->
    log.debug("HTTP {} {}", response.statusCode(), response.uri()));
```

## Regenerating the client

Generated sources are produced by the `openapi-generator-maven-plugin` during the `generate-sources` phase and compiled from `target/generated-sources/openapi`. To regenerate:

```bash
mvn -B clean generate-sources
```

The input spec URL is configured in `pom.xml` (`openapi.spec.url` property). Point it to a tag or commit for reproducible builds.

## Development

| Command | Description |
| --- | --- |
| `mvn verify` | Fetch spec, generate, compile, run tests, build jar + sources + javadoc |
| `mvn clean` | Remove `target/` |

## License

Apache-2.0 — see [LICENSE](./LICENSE).
