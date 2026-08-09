# bukojo — Development Roadmap

A digital bullet journal for Android, faithful to Ryder Carroll's analog method.

## Tech decisions

| Decision | Choice | Why |
|---|---|---|
| Framework | **Native Kotlin + Jetpack Compose** | Android-only target — Flutter's cross-platform value is wasted here. Compose gives the same declarative UI model with first-class platform support (widgets, Material You, predictive back). |
| Architecture | Single-activity, Compose Navigation, ViewModel + Room | Standard modern Android; no extra layers until a screen needs one. |
| Data | Room (SQLite), offline-only | Journaling is private and personal. Manual export/backup instead of accounts and sync. |
| Build | Local: JDK 17 + Android cmdline-tools. CI: GitHub Actions builds debug APKs on push | No Android Studio needed. APKs sideloaded to a real phone for testing. |
| Min SDK | 26 (Android 8.0) | `java.time` without desugaring headaches; covers ~97% of devices. |

## Analog method → app feature map

The core insight of the analog system is **friction as a filter**: rewriting a task by hand each month forces you to decide if it still matters. The app must preserve *deliberate migration* — never auto-roll tasks forward.

| Analog concept | What it is on paper | In bukojo |
|---|---|---|
| **Rapid logging** | Short entries with bullets: `•` task, `○` event, `–` note | One text field, one tap to pick bullet type; nested sub-entries |
| **Task states** | `•` open, `✕` done, `>` migrated, `<` scheduled, ~~struck~~ irrelevant | Tap bullet to complete; long-press for migrate / schedule / strike |
| **Signifiers** | `*` priority, `!` inspiration | Toggleable markers on any entry; priority sorts up |
| **Daily log** | The page you rapid-log into today | Default screen; swipe between days |
| **Monthly log** | Calendar spread + task list for the month | Month view: mini-calendar of events above the month's task list |
| **Future log** | 6–12 month spread for far-off items | Scrolling list of upcoming months; `<` scheduling sends entries here |
| **Migration** | Monthly ritual: review each open task — migrate, schedule, or strike | Guided review flow at month end: shows every open task, forces an explicit choice per task |
| **Collections** | Custom themed pages (books to read, project plans) | User-created named lists holding the same entry types |
| **Index** | Hand-written table of contents with page numbers | Full-text search + auto index of collections and months |
| **Reflection** | AM planning / PM review | Optional daily prompt (later phase) |

Skipped deliberately: habit trackers, hand-drawn layouts/stickers, cloud sync — community add-ons, not the method. Revisit only if the core loop feels solid and you still want them.

## Phases

Each phase ends with an installable APK you can live with for a while before the next starts. Feedback from actual use beats the plan.

### Phase 0 — Toolchain (no app yet)
- Install JDK 17 + Android command-line tools on this machine
- Scaffold Compose project, GitHub Actions workflow producing a debug APK per push
- **Done when:** you sideload a hello-world APK built by CI

### Phase 1 — MVP: the daily log
- Room schema: `entries` (id, text, type, state, date, parent, collection, signifiers)
- Daily log screen: rapid logging, three bullet types, tap-to-complete, swipe between days
- **Done when:** you can replace a paper daily log with the phone for a week

### Phase 2 — Month awareness
- Monthly log (calendar + task list), long-press actions (migrate `>`, schedule `<`, strike)
- Guided monthly migration review
- **Done when:** a month rollover works end-to-end with deliberate migration

### Phase 3 — Long horizon
- Future log; scheduling from any entry
- Collections (create, rename, archive)
- **Done when:** everything a paper journal holds has a home in the app

### Phase 4 — Findability
- Full-text search across all entries; auto index screen
- Signifiers (priority, inspiration) with sort/filter
- Nested sub-entries
- **Done when:** finding an old entry is faster than flipping paper pages

### Phase 5 — Polish
- Export/backup (JSON + markdown) via SAF, import/restore
- Dark theme / Material You dynamic color
- Home-screen widget: today's open tasks + quick add
- Optional daily reflection prompt
- **Done when:** losing the phone wouldn't lose the journal
