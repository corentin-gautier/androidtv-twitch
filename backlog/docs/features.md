---
id: doc-2
title: "Features"
type: specification
---

## Screens

| Screen | Content |
| --- | --- |
| Sign-in | Device code to type at twitch.tv/activate, or a QR code; a new code every 30 min |
| Home | Past broadcasts to continue, live followed channels, most watched streams in the content language, overall and in the categories the user watches |
| Following | Live followed channels as video cards, then offline ones as avatar tiles |
| Browse | Most watched categories; a category page lists its live channels, in French or every language |
| Search | Entered by submitting the top-bar field; live and offline channels apart, the section holding Twitch's top result first |
| Channel | The channel's past broadcasts, plus "Watch live" when it is live |
| Player | Live stream or past broadcast, over every other screen |

- Opening a channel from a list: straight to the stream when live, to its page otherwise.
- Lists give the focus back to the last channel, broadcast, card or category opened.
- Following refreshes once a minute while on screen; the full follow list (up to 1000) every 10 minutes.

## Player

- Live: ad-free (see [Playback](/documentation/4/playback)); Play/Pause resumes at the live edge.
- Past broadcasts: seeking (Left/Right skip 10 s, hold to go faster), resume where stopped on any device, progress bar on every thumbnail.
- Controls overlay: channel avatar (opens the channel page), chat, video quality. Key table: the root README.

## Chat

- Read-only, beside the video, live or replayed in step with a past broadcast.
- Emotes shown as text; name colours lightened when too dark for the background.

## Kept between sessions

- Twitch session (access and refresh tokens); sign-out keeps the preferences.
- Preferred video height (or automatic), content language (French by default, or all), chat shown or hidden.
