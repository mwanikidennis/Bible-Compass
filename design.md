# Bible Compass — Mobile Interface Design

## Product Intent

Bible Compass is a **private, local-first Android companion** for focused Bible reading, question-led study, historical inquiry, and personal reflection. The experience is designed for a 9:16 portrait phone display, with important actions within lower-thumb reach and a calm, futuristic visual language inspired by Manus: deep ink surfaces, luminous cyan guidance, warm manuscript highlights, and restrained data visualizations.

The product does not create a direct private link into the Android system assistant or Gemini internals. Instead, it prepares a structured context package and opens the Android share sheet so the user may intentionally hand that context to an installed assistant, including Gemini where it is available. Personal notes and records remain on the device unless the user explicitly shares a selected context.

## Screen List

| Screen | Primary content and functionality |
|---|---|
| **Compass (Home)** | Daily focus, current reading, quick question entry, three study modes, and a compact insight signal describing the user’s saved study pattern. |
| **Read** | Searchable, offline reading set with selected passages, reading controls, bookmarks, personal highlights, and a one-tap action to create a study note from a passage. |
| **Research** | A chronological history map, themed research cards, source-aware inquiry prompts, and a structured study workspace that links passages, questions, observations, and historical context. |
| **Ask** | Question composer with a method selector—observe, compare, trace, or reflect—and an on-device synthesis workspace. The user can save the question and answer outline locally or intentionally hand an AI-ready context package to Android’s share sheet. |
| **Library** | Local-only notebook of saved notes, bookmarks, investigations, reflection cards, and study signals, with filtering and detail actions. |
| **Settings & Privacy sheet** | Local-only storage explanation, assistant handoff disclosure, data export/reset controls, reading appearance controls, and app behavior information. |

## Key User Flows

| User goal | Flow |
|---|---|
| Begin a guided study | Open **Compass** → select a study mode → open the proposed passage → add an observation or question → save to Library. |
| Investigate a historical question | Open **Research** → select a timeline card → tap “Ask about this context” → refine the question in **Ask** → save the synthesis outline locally. |
| Use the phone’s existing assistant responsibly | Write a question in **Ask** → select a study method → tap “Hand off to phone AI” → review the prepared context → choose the installed assistant from Android’s system share sheet. |
| Build a personal pattern | Save questions, notes, and passages → return to **Compass** → view local study signals and follow-up prompts generated from saved tags and activity. |
| Protect privacy | Use the app without sign-in → records persist in app-local storage → share only a selected prompt/context through Android’s explicit share action. |

## Layout and Interaction Principles

The home screen begins with a small status capsule and a single, readable primary action. The study command field remains near the bottom of the hero card, while tabs provide thumb-friendly switching between Compass, Read, Research, Ask, and Library. Cards use strong hierarchy: a large title, one actionable sentence, then a lower-right affordance. The app never implies access to the user’s full phone data, assistant history, contacts, or Gemini private context.

Study results follow an intentional ladder: **Text → Observation → Context → Connection → Reflection → Next question**. “Forecasting” is expressed as a transparent personal study signal based only on user-saved local study metadata, not as prophecy, factual prediction, or a claim of spiritual authority.

## Brand and Color Choices

| Token | Color | Role |
|---|---|---|
| **Night Ink** | `#0B1020` | Primary dark background; contemplative and focused. |
| **Manus Cyan** | `#58E0D0` | Primary action, active tab, and guided focus. |
| **Scripture Gold** | `#F2C46E` | Passage markers, historical dates, and warm emphasis. |
| **Violet Signal** | `#9B8CFF` | Synthesis, intelligence, and relationship pathways. |
| **Mist** | `#EAF0FA` | High-contrast primary text on dark backgrounds. |
| **Slate** | `#8F9AAD` | Supporting text and metadata. |
| **Deep Surface** | `#131B31` | Layered panels, cards, and bottom navigation. |

The app supports light and dark modes, though the default visual identity is the dark “Night Ink” study environment. Type is deliberately spacious, uses generous line height for scripture reading, and avoids dense dashboards or distracting ornament.

## Data Boundaries

All saved records are stored in **AsyncStorage on the device**: notes, bookmarks, questions, research links, personal tags, and preference settings. A bundled reading collection supports the primary experience without a cloud account. The Assistant Handoff feature uses the Android share sheet and only shares the text the user has chosen at that moment.
