![ThunderID Android SDK](https://raw.githubusercontent.com/thunder-id/thunderid/refs/heads/main/docs/static/assets/images/readme/repo-banner-android-sdk.png)

Android SDK for ThunderID. Provides authentication and user management for native Android applications.

- [Quickstart](https://thunderid.dev/docs/next/getting-started/connect-your-application/android/)
- [API reference](https://thunderid.dev/docs/next/sdks/android/overview/)
- [Sample app](https://github.com/thunder-id/samples/tree/main/quickstarts/quickstart-android)

## Installation

### Gradle

![GitHub release](https://img.shields.io/github/v/release/thunder-id/android-sdks)

Make sure your project's `settings.gradle.kts` includes JitPack:

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("https://jitpack.io")
    }
}
```

```kotlin
dependencies {
    implementation("com.github.thunder-id:android-sdks:<latest-release-tag>")
}
```

For Jetpack Compose UI components, also add:

```kotlin
dependencies {
    implementation("com.github.thunder-id.android-sdks:compose:<latest-release-tag>")
}
```

> [!NOTE]
> Replace `<latest-release-tag>` with the [latest release tag](https://github.com/thunder-id/android-sdks/releases) of the `android-sdks` repository.

## Other OpenID Connect providers

Redirect-based sign-in also works with any standards-compliant OpenID Connect provider. Set
`endpoints.wellKnown` to the provider's discovery URL and leave `baseUrl` out. The SDK reads that document
and takes the authorization, token, revocation, UserInfo and JWKS endpoints from it. Start sign-in with
`signIn()`, which reads the document before it builds the URL.

```kotlin
ThunderIDConfig(
    clientId = "<client-id>",
    afterSignInUrl = "com.example.app://callback",
    endpoints =
        ThunderIDEndpoints(
            wellKnown = "https://idp.example.com/t/acme/oauth2/token/.well-known/openid-configuration",
        ),
)
```

`baseUrl` is required unless `endpoints.wellKnown` is set: with neither, `initialize` fails before any
network call. Both must use HTTPS. `wellKnown` names the document itself, so it does not have to share an
origin with `baseUrl`.

The ID token's `iss` must be the issuer the discovery URL belongs to: the URL without its
`/.well-known/openid-configuration` suffix, or the document's `issuer` when that is the same URL with a
trailing slash. When `wellKnown` has no such suffix, `iss` must be the document's `issuer`.

With no `baseUrl`, every endpoint comes from the document. When it cannot be read, or leaves out an
endpoint the operation needs, the operation fails with an error that names the discovery URL. Everything
that addresses the ThunderID server by `baseUrl` fails with `INVALID_CONFIGURATION` without sending a
request: the app native flows, organization unit sign-in, the user profile (`/users/me`), personal agents,
the device code approval, and the management operations whose collection has no URL of its own under
`endpoints`. Sign-in on a backend needs `baseUrl` too, since there it is the backend.

Setting `baseUrl` as well keeps the ThunderID paths as a fallback: leave `wellKnown` out and the SDK reads
`{baseUrl}/.well-known/openid-configuration`, and when the document cannot be read, or leaves an endpoint
out, the SDK uses the path under `baseUrl`, such as `{baseUrl}/oauth2/token`.

## Backend mode

Set `endpoints.backend` to hand sign-in to a backend your application owns (the Backend for Frontend
pattern of RFC 10017). The backend runs the OAuth flow and keeps the tokens; the app holds only an opaque
session handle.

In backend mode, `baseUrl` is the backend. Each backend endpoint is a path resolved against it, or an
absolute HTTPS URL used as is, and any endpoint left unset defaults to a path under `/api/auth`. Requests
to your API go through the backend's `proxy`: set `endpoints.backend.apiBaseUrl` to the API's base URL,
which defaults to `baseUrl`. Every URL must use HTTPS.

```kotlin
ThunderIDConfig(
    baseUrl = "https://app.example.com", // the backend
    endpoints =
        ThunderIDEndpoints(
            backend =
                ThunderIDBackendEndpoints(
                    apiBaseUrl = "https://api.example.com", // proxied through the backend
                    session = "/auth/session", // resolved against baseUrl
                    signIn = "https://login.example.com/signin", // absolute, used as is
                ),
        ),
)
```

## Personal agents

The agents the signed-in user owns, through the owner self-service API (`/users/me/agents`). These are the user's
own requests: they go through the SDK's transport with the user's token, like the other `/users/me` calls, never
`http.fetcher`.

- `getMeAgents(kind, limit, offset)` lists the user's agents (`AgentKind.PERSONAL` for personal agents only), and
  `getMeAgent(id)` reads one. `updateMeAgent(id, request)` replaces the part an owner may change (the attributes,
  including `name`, the description, the grant types and the redirect URIs); `PersonalAgentFormValues` builds the
  request from an agent and keeps the attributes it does not edit. `deleteMeAgent(id)` deletes one.
- `suspendMeAgent(id)` and `unsuspendMeAgent(id)` place and lift the owner's own suspension, and
  `suspendAllMeAgents()` suspends every personal agent the owner has not already suspended. The owner's suspension
  is independent of the organization's: `MeAgentSuspensionAction.available(status)` offers an unsuspend only while
  the owner holds the agent suspended, and lifting it leaves any other suspension in force.
- `PersonalAgentList` and `PersonalAgentDetails`, with their `Base` variants, show the user's personal agents and
  the actions the app turns on (`suspendable`, `editable`, `deletable`). Deleting and suspending ask for
  confirmation first. `rememberGetMeAgents` and the other `remember*MeAgent*` functions wrap the operations for an
  app that draws its own UI.
- `AgentList` marks a personal agent, and `AgentDetails` shows its kind and who holds a suspension
  (`status.details.appliedBy`). The organization lifts only its own suspension, so for an agent only its owner
  suspended, the lifecycle actions offer Suspend instead of Unsuspend.

## Usage telemetry

Set `telemetry` with an HTTPS `endpoint` and the SDK reports, as codes only, the creates, updates,
deletes and other changes made through its HTTP client (the management operations included), its own
sign-in and sign-out, links opened through `LocalUriHandler` under `ThunderIDProvider`, and the screens
you mark. Events are batched and sent in the background, a failed send is dropped, and nothing is sent
until `consent` returns `true` when it is set. The default format is OpenTelemetry log records over
OTLP/HTTP JSON.

```kotlin
ThunderIDConfig(
    baseUrl = "https://id.example.com",
    telemetry =
        TelemetryConfig(
            endpoint = "https://collector.example.com/v1/logs",
            prefix = "acme",
            context = mapOf("service.name" to "acme-console"),
            consent = { analyticsAllowed },
        ),
)

@Composable
fun ApplicationScreen() {
    TelemetryScreen("/applications/{id}") // reports acme.application.detail-view
    val openExternalLink = rememberOpenExternalLink()
    // Opens the link and reports acme.link.open with its host and first path word.
    TextButton(onClick = { openExternalLink("https://docs.example.com/start") }) { Text("Docs") }
}
```

API events are named by generic rules from the method and path alone (`POST /groups` is `group.create`,
`POST /groups/{id}/members/add` is `group.member-add`), or by the name the API gives in its
`X-Telemetry-Event` response header (`none` leaves the call out). A path of plain words only is named
from them (`POST /import` is `api.import`), and any other change is `api.call` with a path template that
keeps no value from the path. Reads and the SDK's own sign-in and protocol calls are never reported, and
no request or response body is sent. Anything specific to your API comes from `apiEvents`:

- `names` renames an event, keyed by its name or by a method and path such as `POST /import/*`, optionally
  only when the request body sets a field: `"POST /gateways/*/apply ?origin" to "deployment.promote"`.
- `exclude` leaves out URLs, paths below the API such as `/oauth2/**`, or event names; excluding a name
  also leaves out its `-failed` form.
- `parentActions` reports a sub-collection as an action on its parent, such as
  `"sharing-policies" to TelemetryParentActions(create = "share")`.
- `skipWhen` lists request body fields, such as `dryRun`, that mean a call changes nothing.
- `kinds` lists top-level collections, such as `connections`, whose next path word is a kind
  (`POST /connections/google` is `connection.create` with `kind: google`).
- `addressWords` lists words, such as `tree`, after which a path is an address
  (`PUT /organization-units/tree/a/b` is `organization-unit.update`).
- `actions` lists words, such as `suspend`, that end a POST to a sub-collection as an action on the
  parent, besides `add`, `create`, `delete`, `remove` and `update`.

Words that end in `s` but are not plurals, such as `cors` or `sms`, go in the top-level `singularWords`
so they are never read as a collection, in screen names and API events alike: with
`singularWords = listOf("cors")`, `PUT /server-config/cors` is `server-config.update` rather than
`cor.update`. Every event carries the route pattern of the screen the user was on when it happened
(`page.route` in OpenTelemetry), unset before the first screen and on a screen `pages.exclude` hides.
With `format = TelemetryFormat.MAPPING`, a template expression can fall back to a fixed text when it
reads nothing, as in `{{attributes.page | default: /}}`.

`client.track(name, data)` reports anything else. The endpoint gets the app's access token only when it
shares the origin of `baseUrl`; set `token` to send a fixed token instead, or `TelemetryToken.None`. In
backend mode the backend keeps the tokens, so the endpoint never gets an access token, even on the origin
of `baseUrl`: a collector that requires authentication needs a fixed `token` there, such as
`token = TelemetryToken.Value("...")`.

## Playground

The [`playground`](playground) directory contains a Jetpack Compose app that builds this SDK from source and exercises
every capability: capability checks, a component explorer, and a session inspector. See the
[playground README](playground/README.md) to run it against a local ThunderID server.

## Contributing

Please refer to the [Contributing Guide](https://thunderid.dev/community/overview) for the different ways to contribute to this project and the relevant guidelines.

For code contributions, refer to the [Contributing Code](https://thunderid.dev/community/contributing/contributing-code/prerequisites) section for details on the prerequisites and instructions for running ThunderID in development mode.

## License

This project is licensed under the [Apache License 2.0](https://github.com/thunder-id/thunderid/blob/main/LICENSE)
