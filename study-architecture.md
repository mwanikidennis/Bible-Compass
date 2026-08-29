# Bible Compass — Local-First Architecture

## Runtime Boundary

Bible Compass uses the Expo/React Native client as its primary runtime. The supplied server, database, identity, and cloud storage features are intentionally not used by this release. The application has no sign-in requirement, does not transmit the user’s notes to a remote service, and stores personal study records in device-local AsyncStorage.

| Domain | Local representation | Storage behavior |
|---|---|---|
| Scripture reading | Bundled, curated KJV passages with source attribution | Read-only application data available offline. |
| Bookmarks and highlights | Reference, selected verse text, color, and created date | Saved in a single versioned local study ledger. |
| Study notes and questions | Title, body, method, tags, optional scripture reference, and created date | Saved locally until manually removed. |
| Research pathways | Historical period, inquiry prompt, linked passage, and local reflection | Stored with the same local study ledger. |
| Preferences | Reading size, theme, and privacy acknowledgements | Stored locally and never synced. |

## Study Record Model

Every personal item uses a common `StudyRecord` object: a stable local identifier, a `kind` (`note`, `bookmark`, `question`, or `research`), optional passage reference, title, body, tags, and timestamp. This permits a coherent Library view without introducing a cloud database.

## Android Assistant Handoff

The Android operating system does not expose a general public interface that lets a third-party app read, control, or embed the user’s installed Gemini/assistant state. Therefore the app never claims direct access to Gemini’s private context, live phone data, microphone, history, or system-level capabilities.

The practical integration is an **explicit user-controlled context handoff**. Bible Compass creates a clearly labelled plain-text prompt containing only the study question, selected method, selected passage/context, and an instruction to distinguish scripture observation from historical uncertainty. React Native’s platform share action opens the Android system share sheet. The user can then choose a compatible installed app—such as Gemini where the device offers it. The original local record remains on the device.

## Reflective Study Signal

The “forecast” language is intentionally translated into a transparent **next-study signal**. It examines only local record kinds and tags to propose a non-authoritative follow-up—such as comparing saved observation questions with nearby historical context. It is neither a factual prediction, spiritual claim, nor a predictive model of the user.

## Content Scope for This Test Build

The reader includes a curated set of public-domain KJV anchor passages rather than a full searchable 66-book corpus. The reading collection is intentionally small enough to remain reliable offline in a test application while the full-text import can later be expanded from a validated public-domain source. The in-app credits identify the KJV 1769 JSON source and Project Gutenberg’s public-domain KJV listing.
