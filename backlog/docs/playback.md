---
id: doc-4
title: "Playback"
type: specification
---

## Ad-free live streams

- Twitch stitches ads into the HLS playlist depending on the player the access token was requested for.
- `StreamResolver` asks for a token as each source in turn and keeps the first playlist without a `stitched-ad` marker; if all have ads, the first one with ads.

| Order | Platform | Player type |
| --- | --- | --- |
| 1 | web | embed |
| 2 | web | popout |
| 3 | android | site |
| 4 | web | frontpage |
| 5 | web | autoplay (low resolution, last resort) |

- The multivariant playlist is handed to ExoPlayer as a `data:` URI: fetching the URL again would open a new Twitch session with its own ads.
- `AdDetectingPlaylistParserFactory` reads every playlist refresh; when ads appear mid-stream, the player re-resolves, skipping the current source.
- When every source has ads, switching stops for 45 s instead of reloading in a loop.

## Sub-only past broadcasts

- The playlist server refuses a sub-only VOD's token (HTTP 403), but its segments stay public on the CDN (same trick as the TwitchNoSub extension).
- `resolveVideo` catches the 403 and builds a multivariant playlist pointing at `https://<cdn>.cloudfront.net/<path>/<quality>/index-dvr.m3u8`.
- `<path>` comes from the VOD's storyboard URL (`seekPreviewsURL`), else its thumbnail; qualities from the token's `chansub.restricted_bitrates`, else only the source (`chunked`).
- Past broadcasts carry no stitched ads: one source is enough.

## Watch progress

- Two records: the device's (`WatchStore`, last 100 broadcasts, with metadata) and Twitch's (`video.self.viewingHistory`, fed by every device).
- `WatchProgress` (pure, tested) takes the most recent of the two to resume, to restart a finished VOD, and to list unfinished ones.
- Stopped within 60 s of the end counts as watched.
- Saved locally and reported to Twitch (`updateUserViewedVideo`) on stop and every 10 s; a failed report is only logged.

## Chat

- Connected only while its panel is shown; 150 lines kept.
- Live: IRC over WebSocket, reconnects 3 s after a drop.
- Past broadcast: GQL `video.comments(contentOffsetSeconds:)`, paged by offset only. Pages of about 60 lines start a little before the offset, so they overlap and are deduplicated by id. A jump in playback restarts from the new position.
