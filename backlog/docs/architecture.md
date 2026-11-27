---
id: doc-3
title: "Architecture"
type: specification
---

## Packages

| Package | Role |
| --- | --- |
| `data/` | `TwitchApi` (every Twitch call), `AuthStore` (session, preferences), `WatchStore` and `WatchProgress` (VOD progress), `Models` |
| `playback/` | `StreamResolver`, `StreamPlayer`, `AdDetectingPlaylistParserFactory`, `TwitchPlaylists`, `TwitchVods`, `Chat`, `TwitchChat` |
| `ui/` | `AppViewModel`, `App`, one file per screen, `Components`, `Theme`, `Format` |

Libraries: Compose (ui, foundation, animation, no Material), Media3 ExoPlayer + HLS, OkHttp, Coil, ZXing (QR code), coroutines.

## Twitch APIs

The app signs in as Twitch's own TV app (device code flow with its client ID), not as a registered app. Scopes: `user:read:follows user_read`.

| API | Used for |
| --- | --- |
| GQL (`gql.twitch.tv`, private) | Search, channel details, past broadcasts, watch history, top streams, categories, VOD chat replay, playback tokens, progress reports |
| Helix (`api.twitch.tv`, public) | Followed channels (GQL refuses them to this client), channel avatars |
| IRC over WebSocket | Live chat, anonymous `justinfan` login |

- GQL refuses personalised recommendations to this client: home suggestions are the most watched streams instead.
- GQL answers HTTP 200 with a null field and an `errors` entry on partial failure: `gql()` throws on any error.
- A 401 triggers one token refresh; a 401 after it throws `UnauthorizedException`, which signs the user out (how a session missing a scope gets recreated).

## UI state

- One `AppViewModel` holds all state; `App.kt` switches screens on it, no navigation library.
- Layering: `playing` over `channelPage` over `categoryPage` over the tabbed home screen (Home, Following, Browse, Search).
- Text goes through `Label`, focus through `Modifier.focusRing`: white ring = focused, white fill = selected.
- Designs: `design.figcraft` at the root (FigCraft), one 1280×720 frame per screen, matching the app as built; ×0.75 gives dp (a TV is 960×540 dp). Change the design there before a big UI change.
