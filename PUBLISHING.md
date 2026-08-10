# Publishing bukojo to Google Play — a first-timer's guide

Written for Paolo, who hasn't done this before. Goal: get the **tip jar working
end-to-end** with the least fuss, and leave a clear path to a public launch later.

The tip-jar *code* is already built and merged (see `TIPJAR_kotlin_handoff.md` for
how it works). This doc is only about the Play Console / store side.

---

## The mental model (read this first)

Two separate things — people conflate them:

- **(A) A developer account + the app container.** One-time setup.
- **(B) The three tip products inside the app** (`tip_coffee` / `tip_snack` /
  `tip_meal`). Quick, but only possible after (A) exists and a build is uploaded.

Two milestones — pick based on how far you want to go:

| Milestone | Track | Effort | What it gets you |
|---|---|---|---|
| **Test tips myself** | Internal testing | Light, available immediately | Prove the tip flow works end-to-end (real Play UI, no charge to license testers) |
| **Launch to the public** | Production | Heavy | Anyone can install and tip |

**Recommendation: do the internal-testing milestone first.** Public launch is a
separate, later project — see the last section.

> ⚠️ New **personal** developer accounts must run a **20-testers-for-14-days** test
> before Google grants production access. That rule is for *production only* —
> internal testing skips it. Another reason to start with internal testing.

---

## Ordered path

### Only you can do these (need your identity / money / Google login)

1. **Create a Google Play developer account** — https://play.google.com/console
   - One-time **$25 USD** fee.
   - Choose **Personal** (Organization needs a D-U-N-S business number).
   - Expect **identity verification** (photo ID). Not instant — clears in a day or
     two. Start this first; it runs in the background.
2. **Set up a payments profile** — required before in-app products exist. Google
   needs your bank details to pay out tips (they keep 15%).
3. **Create the app** in the console: name `bukojo`, type **App**, **Free**, accept
   the declarations.
4. **Create the 3 tip products + add yourself as a license tester** — follow
   `TIPJAR_kotlin_handoff.md` §2. Product IDs must match the code exactly:
   `tip_coffee`, `tip_snack`, `tip_meal`. Set each **Active**. License testers buy
   for real without being charged.

### The dev/build side (ask the agent to do these — they're the real blockers)

- [ ] **Generate an upload keystore + wire up release signing.** Builds so far are
      *debug*-signed; Play needs a *release*-signed **AAB** (Android App Bundle, not
      APK). The keystore is a password-protected file proving updates come from you.
      **Lose it and you can't update the app** — back it up (password manager + a
      second location).
- [ ] **Build the signed release AAB** — this is the file you upload.
- [ ] **Draft a privacy policy** — Play requires a URL even for a billing app.
      bukojo is offline and collects nothing, so it's short; host free on GitHub
      Pages.
- [ ] **Fill the Data Safety form** — since bukojo stores everything on-device and
      collects nothing, this is the simple "no data collected/shared" path.

### Then, to actually test tips

1. Upload the AAB to the **Internal testing** track.
2. Wait a few hours — product queries return empty until Google processes the first
   release.
3. Install bukojo **from the Play internal-testing link** using your license-tester
   account (billing does **not** work on a sideloaded debug build — see
   `TIPJAR_kotlin_handoff.md` §6).
4. Open the Tip jar → the three tiers should load with prices → tap one → complete
   the (free, for testers) purchase → "Thank you 💛".

---

## Gotchas / honest heads-ups

- **Cost:** $25 once. Tips: Google takes 15% (first $1M/yr).
- **Time:** identity verification takes a day or two — not instant.
- **Empty tip list** almost always means: release not processed yet (wait), product
  IDs don't match, or you're not installing from a Play track. Not a code bug.
- **Keystore is irreplaceable.** Back it up the day it's created.

---

## Later: public launch (separate project)

When you want anyone to install it, you'll also need: an app icon, a feature
graphic, phone screenshots, a short + full description, a content-rating
questionnaire, and (for a new personal account) the **20-testers / 14-day** run
before production access is granted. Kora's final design pass will produce the
icon + screenshots naturally, so this is best done *after* the design pass.

---

## Status checklist

- [x] Tip-jar code built, verified, merged (`408d32f`)
- [ ] Developer account created ($25, identity verified)
- [ ] Payments profile set up
- [ ] App created in console
- [ ] Release keystore generated + signing wired up  ← *agent can do anytime*
- [ ] Signed release AAB built                        ← *agent can do anytime*
- [ ] Privacy policy drafted + hosted                 ← *agent can do anytime*
- [ ] 3 tip products created + set Active
- [ ] Self added as license tester
- [ ] AAB uploaded to Internal testing
- [ ] Tip flow tested end-to-end on a real device
