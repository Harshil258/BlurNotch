# UX implementation coverage

Source: DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md. Scenario expectations are preserved below. NOT RUN means behavior has not been verified. Implementation coverage requires source review before promotion to PASS.

| Scenario | Context | Expected behavior | Priority | Verification |
|---|---|---|---|---|
| MX-A01 | Fresh launch, zero notifications and activities → single tap idle pill | Open genuinely useful Quick Controls; no placeholder message | P0 | NOT RUN |
| MX-A02 | Idle pill → user long-presses | Open Island customization/settings, not Quick Controls; back restores idle | P1 | NOT RUN |
| MX-A03 | Idle pill → fast double tap | Only one Quick Controls opening; second tap cannot hit a newly appeared switch | P0 | NOT RUN |
| MX-A04 | Exactly one eligible notification → tap compact | Expand that notification **inside** Main; do not launch app | P0 | NOT RUN |
| MX-A05 | 2, 12 or 50 eligible notifications → tap compact | Open horizontal pager newest-first, show accurate eligible count | P0 | NOT RUN |
| MX-A06 | Music playing, unread notification waiting → tap music compact | Expand music controls; notification available as explicit companion/indicator | P1 | NOT RUN |
| MX-A07 | No item, media stops → compact activity removed | Return to idle compact, still tappable for Quick Controls | P1 | NOT RUN |
| MX-A08 | One eligible item disappears while compact | Resolve to idle or another active domain without flashing an empty card | P0 | NOT RUN |
| MX-A09 | Compact is shown over full-screen game → user wants quiet | Apply quiet/game policy: suppress disruptive auto-preview, retain accessible queue | P1 | NOT RUN |
| MX-A10 | Compact pill is partially covered by camera cutout | Anchor to actual inset/cutout; shrink content safely, not touch target invisibly | P0 | NOT RUN |
| MX-A11 | User has never granted notification access | Explain benefit and permission in own settings; Quick Controls remain honest about available functions | P0 | NOT RUN |
| MX-A12 | User returns after many hours with large queue | First intentional tap opens newest-first pager without autoplaying 50 previews | P1 | NOT RUN |
| MX-B01 | Idle → first ordinary message arrives | Readable transient preview, then compact with item retained | P0 | NOT RUN |
| MX-B02 | Transient preview → user taps empty background | Take user ownership of same item where hit area makes intent clear; no accidental app launch | P1 | NOT RUN |
| MX-B03 | Transient preview → another ordinary item arrives | Keep current Main until timer; spawn child underneath, add canonical key | P0 | NOT RUN |
| MX-B04 | Preview showing → ten items arrive in 300ms | Coalesce birth animations and `+N`; no sequence of ten full-card takeovers | P1 | NOT RUN |
| MX-B05 | Same key receives timestamp/icon repaint | Refresh only meaningful visible field; do not replay birth animation or increment queue | P0 | NOT RUN |
| MX-B06 | Same conversation gets new actual message | Update existing keyed card/thread and show new content indicator; no duplicated identity | P1 | NOT RUN |
| MX-B07 | Notification has no text | Use app/source identity and truthful available summary; never invent a body | P0 | NOT RUN |
| MX-B08 | Very long message posted | Show bounded preview with clear affordance to expand/read; timer begins after readable layout settles | P1 | NOT RUN |
| MX-B09 | Two items share posting timestamp | Deterministic tie-breaker; no pager or child order flicker | P1 | NOT RUN |
| MX-B10 | Silent channel or DND-muted content arrives | Queue if eligible but no unsolicited expanded preview; honor channel/user choice | P0 | NOT RUN |
| MX-B11 | Ongoing sync/progress updates every second | In-place status if eligible, not one notification or mini per update | P1 | NOT RUN |
| MX-B12 | Previously Island-dismissed delivery updates 64%→66% | Remain suppressed; no renewed preview | P0 | NOT RUN |
| MX-B13 | Dismissed delivery reaches first nearby milestone | One truthful milestone preview when compact; retain updated item in queue and Android shade | P0 | NOT RUN |
| MX-B14 | Original transient preview removed before timeout | Cancel its timer safely; select appropriate surviving compact/preview, no ghost image | P0 | NOT RUN |
| MX-C01 | User opens pager containing 12 alerts | Page 1 is newest at fresh entry; horizontal swipes change by one selected stable key | P0 | NOT RUN |
| MX-C02 | User has swiped to page 5 → a new alert arrives | **Keep page 5**; show New/count and child below, no content jump | P0 | NOT RUN |
| MX-C03 | Pager on page 5 → two older items update | Stay on same key; update relevant fields without resetting scroll | P0 | NOT RUN |
| MX-C04 | Pager currently selected notification removed by source | Next at same position, else previous; remain expanded | P0 | NOT RUN |
| MX-C05 | User taps Island `×` while on pager page | Island-only suppress selected by default; OS notification remains; next/previous logic | P0 | NOT RUN |
| MX-C06 | User dismisses last Island item, no other active domain | Smooth transition to idle compact, next tap Quick Controls | P0 | NOT RUN |
| MX-C07 | User removes one item while a child for another key is visible | Remove only intended key; unaffected child and Main preserve identity | P0 | NOT RUN |
| MX-C08 | User reads long paragraph at scrolled position → same key updates | Preserve reading anchor; stage appended messages or provide New indicator instead of jumping | P1 | NOT RUN |
| MX-C09 | User reaches bottom of a conversation card with pending new messages | Reveal newest content with low-disruption update; clear per-card New marker | P1 | NOT RUN |
| MX-C10 | User swipes pager quickly across several cards | Settle exactly one selected key, skip accidental intermediate action dispatch | P0 | NOT RUN |
| MX-C11 | User starts horizontal swipe but reverses direction | Return or settle based on threshold; never change stable key twice | P1 | NOT RUN |
| MX-C12 | Pager has 1 item after many removals | Stay expanded on single card while user owns it; remove pager indicators without closing | P1 | NOT RUN |
| MX-C13 | Pager has 50 active entries; 51st arrives | Apply bounded, documented eviction only to oldest non-selected eligible entry; never evict currently selected | P1 | NOT RUN |
| MX-C14 | User collapses pager then reopens shortly | Restore selected key if still valid in same session; otherwise newest-first | P1 | NOT RUN |
| MX-C15 | User reopens after many hours/new session | Start at newest; no stale pagination cursor | P1 | NOT RUN |
| MX-C16 | Group summary and individual Android notifications both active | Do not count summary plus children twice; preserve genuine distinct messages | P0 | NOT RUN |
| MX-C17 | App updates notification ranking or ordering while user reads | Store selection by stable key; visual order can update without jumping current card | P0 | NOT RUN |
| MX-C18 | User explicitly taps Open on a card | Dispatch only valid source contentIntent; collapse/restore per result, not on mere card background tap | P0 | NOT RUN |
| MX-D01 | WhatsApp A user-expanded → Telegram B posted | **Keep A as Main; B buds out below A**; selected key and scroll untouched | P0 | NOT RUN |
| MX-D02 | A + child B → Instagram C posted | C appears immediately below A; B shifts downward smoothly | P0 | NOT RUN |
| MX-D03 | A + B + C → Email D posted | D takes top child position, C/B shift; obey adaptive cap and `+N` | P0 | NOT RUN |
| MX-D04 | Small phone with little free vertical space | Show only one safe child or badge; never cover essential Main or underlying controls | P0 | NOT RUN |
| MX-D05 | Medium phone with sufficient space | Up to two child cards, newest immediately under Main | P1 | NOT RUN |
| MX-D06 | Large phone with sufficient space | Up to three children, still subordinate to Main | P1 | NOT RUN |
| MX-D07 | Three visible plus five waiting | Show meaningful `+5` overflow for pending child notices, not total pager count | P0 | NOT RUN |
| MX-D08 | User taps B child while A is Main | B promotes/morphs into Main; A remains queued for pager | P0 | NOT RUN |
| MX-D09 | User taps an older visible child while newer child above | Promote precisely the tapped key; no promotion of topmost by mistake | P0 | NOT RUN |
| MX-D10 | User taps overflow `+N` | Explicitly enter new-arrivals pager context, keep previous selected key in navigation history | P1 | NOT RUN |
| MX-D11 | Child B expires without touch | B visually merges into Main/compact representation; remains in canonical queue/shade | P0 | NOT RUN |
| MX-D12 | Child B touched near timeout | Pause B's timer immediately, then resume with grace after release | P0 | NOT RUN |
| MX-D13 | Child C arrives while B timer running | B timer continues independently; no blanket TTL restart | P0 | NOT RUN |
| MX-D14 | Child B expires during A→C promotion animation | Ignore stale end callback if generation changed; never remove or re-promote phantom B | P0 | NOT RUN |
| MX-D15 | Source app cancels child B during entry | Cancel child animation/touch target and queue item; do not flash stale B | P0 | NOT RUN |
| MX-D16 | Source app updates child B body | Update that same child identity in place without resetting its age for cosmetic updates | P1 | NOT RUN |
| MX-D17 | Two posts from same Android notification key in burst | One child with latest safe content; no duplicate chip or count | P0 | NOT RUN |
| MX-D18 | Two distinct conversations from same app arrive | Two canonical keys; individual children if source identifies them separately | P1 | NOT RUN |
| MX-D19 | Child is on screen → user swipes main pager horizontally | Main pager changes only by deliberate main gesture; children remain independent | P0 | NOT RUN |
| MX-D20 | User begins touch on moving child during reflow | Lock hit-target to key at pointer-down; never select child occupying final coordinate | P0 | NOT RUN |
| MX-D21 | User drags from child into Main | Cancel/promote according to clear threshold; never trigger both pager and child action | P0 | NOT RUN |
| MX-D22 | User manually collapses Main with 2 children visible | Children gracefully retire with compact transition; queue survives intact | P0 | NOT RUN |
| MX-D23 | Main auto-transient preview reaches TTL with children | Collapse together into appropriate compact presence, child queue items retained | P1 | NOT RUN |
| MX-D24 | Main selected key source-removed while children exist | Select next/previous main key or activity; keep surviving child keys, remeasure stack | P0 | NOT RUN |
| MX-D25 | Child B promoted while reply draft exists in A | Protect draft; block unsafe focus transfer or explicitly preserve/recover draft before promotion | P0 | NOT RUN |
| MX-D26 | Child B receives important update after already merging | Update queue; new child only for a new meaningful event eligible under suppression/rate policy | P1 | NOT RUN |
| MX-D27 | New child arrives while keyboard occupies lower half | Preserve editor and keyboard; shrink visible stack or defer visual children, count safely | P0 | NOT RUN |
| MX-D28 | Twenty-five unique notifications arrive within seconds | Queue/dedupe all eligible; animate bounded newest subset and `+N`; avoid layout thrash | P1 | NOT RUN |
| MX-D29 | A notification arrives while user has pinned expanded media | Keep media controls as Main; display new alert underneath in child form | P0 | NOT RUN |
| MX-D30 | Reduced motion/TalkBack focus active on child | Preserve semantics/order and tap-to-promote; use short fade or quiet update, pause focused child's TTL | P0 | NOT RUN |
| MX-E01 | Expanded notification → upward swipe | Collapse visual to compact; do not delete Android or Island queue item | P0 | NOT RUN |
| MX-E02 | Expanded Main → safe outside tap | Collapse without consuming unrelated app tap **only if device-proven**; otherwise provide explicit close/Back | P0 | NOT RUN |
| MX-E03 | User presses Back while expanded | Close nearest owned transient/editor layer first, then Main, without OS notification cancellation | P0 | NOT RUN |
| MX-E04 | User presses Back while inline reply keyboard open | Hide keyboard first with draft preserved; second Back may collapse | P0 | NOT RUN |
| MX-E05 | Diagonal drag starts in pager | Claim one axis after touch slop; cannot page and collapse on same gesture | P0 | NOT RUN |
| MX-E06 | Horizontal swipe starts on a real horizontal slider/media scrubber | Slider owns gesture; do not change pager | P0 | NOT RUN |
| MX-E07 | Swipe up starts inside scrollable long message body | Scroll content until boundary; explicit collapse gesture only in appropriate parent region | P1 | NOT RUN |
| MX-E08 | Second tap lands while compact morphs into expanded action row | Bind to original pointer-down target/generation; cannot trigger newly placed `×`/End Call | P0 | NOT RUN |
| MX-E09 | User presses and holds child B | Preserve child / pause TTL; optional context menu only if useful, no fake actions | P1 | NOT RUN |
| MX-E10 | User starts action tap but notification disappears before pointer-up | Cancel action and show unobtrusive expired/unavailable feedback | P0 | NOT RUN |
| MX-E11 | User performs two-finger touch during morph | Do not dispatch duplicate actions, cancel ambiguous gesture safely | P1 | NOT RUN |
| MX-E12 | Tiny compact icon looks like button but has no action | Do not make misleading independent hitbox; accessible entire pill as primary action | P1 | NOT RUN |
| MX-E13 | User tries compact upward swipe | Safe no-op/subtle feedback, never dismiss all | P0 | NOT RUN |
| MX-E14 | User swipes down from status bar over Island | Do not hijack system notification shade gesture; disable competing gesture where OEM collision exists | P0 | NOT RUN |
| MX-E15 | One-handed user taps near rounded edge | Generous but bounded target; no invisible region over unrelated app controls | P1 | NOT RUN |
| MX-E16 | Touch moves outside overlay after child press | Correct cancel/release behavior; expiry resumes; no phantom promotion or tap-through | P0 | NOT RUN |
| MX-F01 | Notification includes real `RemoteInput` reply | Show Reply; open proper composer; submit once through source PendingIntent | P0 | NOT RUN |
| MX-F02 | Notification has no reply capability | Do not fabricate Reply; offer Open only if source contentIntent exists | P0 | NOT RUN |
| MX-F03 | User types multiline reply; new messages arrive | Keep editor focus and cursor; quiet new child/badge if spatially safe | P0 | NOT RUN |
| MX-F04 | User taps Send twice rapidly | One semantic send execution, feedback pending/result; no duplicate dispatch | P0 | NOT RUN |
| MX-F05 | Reply PendingIntent canceled while typing | Keep draft long enough to copy/recover locally; show error, do not say Sent | P0 | NOT RUN |
| MX-F06 | User dismisses reply editor with unfinished draft | Confirm only when valuable; keep short-lived unlocked in-memory draft, never send automatically | P1 | NOT RUN |
| MX-F07 | Source removes notification while composing | Disable Send, show source gone; give safe local copy if text is still present, then clean secret memory | P0 | NOT RUN |
| MX-F08 | User taps source-backed Mark as read | Dispatch actual source action once; only show success if acknowledged/observable | P0 | NOT RUN |
| MX-F09 | Notification includes image/large media thumbnail | Stable aspect/crop and loading skeleton; image must not resize Main unexpectedly on async completion | P1 | NOT RUN |
| MX-F10 | Notification contains links and action buttons | Make targets distinct with meaningful labels; arbitrary body tap never automatically opens links | P1 | NOT RUN |
| MX-F11 | Source offers three or more actions | Surface max two high-value real actions with real overflow; preserve availability of others | P1 | NOT RUN |
| MX-F12 | Source action requires unlock/authentication | Defer to Android security flow; never bypass or draw fake successful state | P0 | NOT RUN |
| MX-F13 | User taps destructive source action | Make semantics explicit; if irreversible, confirm where appropriate; do not confuse with Island-only `×` | P0 | NOT RUN |
| MX-F14 | Action fails due to app removal, revoked PendingIntent or stale key | Show brief failure and leave recoverable Main state; do not silently consume item | P0 | NOT RUN |
| MX-F15 | Message contains mixed languages, emoji, RTL numbers or line breaks | Preserve meaningful readable text without invalid glyphs/RTL mirroring of numeric values | P1 | NOT RUN |
| MX-F16 | A text message says “OTP”, bank balance or confidential content | Apply conservative privacy presentation; do not echo sensitive body in animation thumbnail/debug traces | P0 | NOT RUN |
| MX-G01 | User reads pager → verified ringing call arrives | Call may preempt Main; suspend selected key and children; preserve restore context | P0 | NOT RUN |
| MX-G02 | Caller declines/ends quick call and device remains unlocked | Restore prior user-owned page if key still active and restoration safe; else compact | P1 | NOT RUN |
| MX-G03 | Incoming call has no supported answer/decline PendingIntent/role | Show truthful status/OS route only; no decorative fake answer buttons | P0 | NOT RUN |
| MX-G04 | User swipes call presentation upward | Minimize Island visual only; never decline/terminate call | P0 | NOT RUN |
| MX-G05 | Second caller/waiting call while first active | Follow source/Telecom truth; never invent conference capability or merge OS calls | P0 | NOT RUN |
| MX-G06 | Call connects as user is replying | Suspend edit without sending; safely resume draft if still relevant | P0 | NOT RUN |
| MX-G07 | Media compact playing → normal message arrives | Temporary preview if allowed, then restore media compact plus notification indication | P1 | NOT RUN |
| MX-G08 | User-expanded media controls → message arrives | Keep music Main; produce mini below, no media pause | P0 | NOT RUN |
| MX-G09 | Headset pause/play pressed while a child animates | Update media state without repositioning unrelated child or losing Main owner | P1 | NOT RUN |
| MX-G10 | Media session disappears while user expands music | Transition to next valid domain/compact; never leave ghost play/pause controls | P0 | NOT RUN |
| MX-G11 | Two independent ongoing activities (music + navigation) | Select contextually relevant primary and truthful compact companion; no fabricated empty bubble | P1 | NOT RUN |
| MX-G12 | Navigation next turn imminent while ordinary preview shown | Promote reliable next-turn instruction within bounded context; ordinary message remains queued | P1 | NOT RUN |
| MX-G13 | User is actively typing when navigation update arrives | Do not erase draft/IME; show safe compact urgency indicator or defer until focus is released | P0 | NOT RUN |
| MX-G14 | Navigation ETA changes by seconds | Update status in place, not a new urgent banner each time | P1 | NOT RUN |
| MX-G15 | Timer is close to ending and media controls are open | Preserve primary ownership until genuine timer completion, then bounded urgent alert | P1 | NOT RUN |
| MX-G16 | Timer/alarm actually completes | High-salience but truthful event; no auto-stop and no fake system alarm action | P0 | NOT RUN |
| MX-G17 | Actual recording/screen recording ongoing | Persistent trustworthy indicator when available; collapsing Island must not stop recording | P0 | NOT RUN |
| MX-G18 | User changes volume five times in quick succession | One coalesced status HUD with latest value; never five queued alerts | P1 | NOT RUN |
| MX-G19 | Bluetooth connects/disconnects repeatedly | Deduplicate short status changes; no repeated popup storm | P1 | NOT RUN |
| MX-G20 | Phone starts charging/low battery while user reads Main | Brief compact status or subtle companion, not takeover of Main | P1 | NOT RUN |
| MX-G21 | Critical OS permission/call/emergency surface appears | Yield/retreat and avoid unsafe overlay of OS-critical UI | P0 | NOT RUN |
| MX-G22 | Delivery update while user-expanded navigation is active | Ordinary progress stays child/queue; verified urgent arrival milestone may receive bounded prominence | P1 | NOT RUN |
| MX-H01 | Screen locks while private Main is open | Redact/hide body immediately; close unsafe actions and sensitive drafts | P0 | NOT RUN |
| MX-H02 | User unlocks after lock-screen redaction | Reconcile active source keys, restore only safe context; no stale secret flash | P0 | NOT RUN |
| MX-H03 | OTP/bank message arrives while locked | Generic app/category indicator or no preview, not OTP digits or amount | P0 | NOT RUN |
| MX-H04 | Work-profile notification arrives on personal side | Respect profile identity and lock state; never merge profile content in another user's queue | P0 | NOT RUN |
| MX-H05 | Work profile is paused/locked mid-preview | Remove/redact visible work content immediately; preserve allowed personal queue | P0 | NOT RUN |
| MX-H06 | Screen sharing/recording is known and sensitive preview is active | Redact per policy/capability; avoid exposing body; never pretend detection is universal | P0 | NOT RUN |
| MX-H07 | User enters authentication/payment app | Use conservative overlay policy when reliable signals/OS window rules require it; do not fake secure-window detection | P0 | NOT RUN |
| MX-H08 | Notification-listener permission revoked while Main open | Stop using stale content, clear ephemeral data, guide to reconnect in own UI | P0 | NOT RUN |
| MX-H09 | Overlay permission revoked while active | Tear down overlays safely; leave no invisible interception window or retry loop | P0 | NOT RUN |
| MX-H10 | User enables DND/Focus while many mini children active | Respect suppression going forward; merge/minimize low-priority children without queue destruction | P0 | NOT RUN |
| MX-H11 | App-specific Island mute rule enabled | Keep OS notification untouched and honor Island-only filter; don't claim it was read | P1 | NOT RUN |
| MX-H12 | User selects optional × “also clear Android shade” | Confirm semantics once in settings; execute only if clearable/permitted, never for ongoing unsafe notification | P0 | NOT RUN |
| MX-H13 | OS source notification is non-clearable | `×` defaults Island-only, OS cancellation affordance disabled/accurately explained | P0 | NOT RUN |
| MX-H14 | User switches Android user or managed profile | Flush old profile's transient state/selection/drafts before showing new profile data | P0 | NOT RUN |
| MX-H15 | Developer opens debug event trace | Show hashed key/event/state/reason, not message content/OTP/reply text | P0 | NOT RUN |
| MX-H16 | Unknown source classification might be urgent or private | Prefer truthful conservative behavior and user-configurable override to speculative AI-like priority certainty | P0 | NOT RUN |
| MX-I01 | 320dp-wide Android phone shows long contact name | Measure real content, ellipsize only secondary text, maintain useful actions and margins | P0 | NOT RUN |
| MX-I02 | Large phone with wide cutout | Anchor Main to measured cutout/insets; maximize safe width without generic fixed-pixel positioning | P0 | NOT RUN |
| MX-I03 | Left/right offset punch-hole or unusual camera hardware | Device-calibrated safe bounds; do not place live controls over cutout | P0 | NOT RUN |
| MX-I04 | Device rotates while Main + children visible | Recalculate geometry, preserve selected key, suppress unsafe animation/touch ghosting | P0 | NOT RUN |
| MX-I05 | Foldable moves between inner/outer display | Recompose responsive stack count and width; preserve identity/queue | P1 | NOT RUN |
| MX-I06 | Keyboard opens when 3 children visible | Protect editor; use one/no visible child and +N where safe; no keyboard overlap | P0 | NOT RUN |
| MX-I07 | User increases font scale to 1.5x | Expand measured surfaces within bounds, wrap readable text, preserve action labels | P0 | NOT RUN |
| MX-I08 | Font scale 2x, short viewport | Prioritize message identity and one safe action; offer Open to see rest, never clip critical controls | P0 | NOT RUN |
| MX-I09 | TalkBack enabled and user navigates pager | Offer explicit Next/Previous accessibility actions and announce position/total without exposing private text | P0 | NOT RUN |
| MX-I10 | TalkBack focuses a mini child | Pause its visual TTL while focused; label source and action “Open new notification” | P0 | NOT RUN |
| MX-I11 | Touch exploration traverses Main and children | Main first, then newest child to oldest, then overflow; predictable semantic order | P1 | NOT RUN |
| MX-I12 | Reduce Motion enabled | Remove long spring travel/budding while retaining clear state changes and semantic announcements | P0 | NOT RUN |
| MX-I13 | RTL layout (Gujarati/Arabic/Hebrew mix) | Mirror layout/navigation affordances where semantic; preserve phone numbers/timestamps and direction-critical icons | P1 | NOT RUN |
| MX-I14 | Bright outdoor sunlight, black surface, low contrast text | High enough contrast, readable labels/metrics, no low-opacity primary text | P1 | NOT RUN |
| MX-I15 | Motor impairment / shaky tap on small chip | At least practical 48dp effective action targets with safe separation; no overlapping hit areas | P0 | NOT RUN |
| MX-I16 | User has vibration disabled / hearing impairment | Every event remains understandable visually and through accessibility semantics; haptics/audio never mandatory | P1 | NOT RUN |
| MX-J01 | Listener reconnects after process death | Reconcile active notifications by real keys; clear stale mini animations, pending effects and secret drafts | P0 | NOT RUN |
| MX-J02 | System reposts 20 existing notifications at startup | Rebuild queue silently; no 20 “new” previews; distinguish sync from actual arrival | P0 | NOT RUN |
| MX-J03 | Source removes key concurrently with user tapping its child | Event-serialize; prevent ghost promotion and invalid PendingIntent | P0 | NOT RUN |
| MX-J04 | Window is resizing while child timeout fires | Generation/epoch guards prevent orphan touch areas and stale final placement | P0 | NOT RUN |
| MX-J05 | Android overlay bounds include transparent margins | Test pass-through physically; never assume `FLAG_NOT_TOUCH_MODAL` makes interior transparent regions click-through | P0 | NOT RUN |
| MX-J06 | Underlying app button is directly below mini-Island | Keep independently bounded touch regions; verify app receives taps outside actual Island controls | P0 | NOT RUN |
| MX-J07 | Android 12+ untrusted-overlay touch protection blocks pass-through | Use verified topology/fallback, do not disable platform security to make demo pass | P0 | NOT RUN |
| MX-J08 | 60/90/120Hz display or low-end 30/60Hz phone | Time-based animation, stable queue semantics, no frame-dependent timer drift | P1 | NOT RUN |
| MX-J09 | Battery Saver restricts background work | Keep reducer deterministic; reduce decorative motion/work, preserve core queue semantics | P1 | NOT RUN |
| MX-J10 | App/service restart occurs while user is replying | Never auto-send, persist no raw secret draft unnecessarily; re-enter safe compact after reconcile | P0 | NOT RUN |
| MX-J11 | Artwork loading finishes after its notification removed | Ignore stale result by identity/generation; no reappearance | P0 | NOT RUN |
| MX-J12 | Notification permission/access changes with Main expanded | Remove unsupported actions immediately; never leave phantom buttons | P0 | NOT RUN |
| MX-J13 | Device receives 100 notifications overnight | Bound in-memory representation, show accurate eligible count policy, no animation backlog | P1 | NOT RUN |
| MX-J14 | User quickly rotates, locks, unlocks and taps back | Deterministic safe state, no duplicate overlays or retained unsafe hitboxes | P0 | NOT RUN |
| MX-J15 | Debug Playground scenario passes in preview only | Label logic/UI preview PASS, device overlay touch `UNVERIFIED` until instrumented device evidence | P0 | NOT RUN |
| MX-J16 | OEM changes notification posting/update behavior | Adapter normalizes live keys and capabilities; missing signals degrade gracefully | P0 | NOT RUN |


Confirmed source gaps addressed in this pass

- Notification removal no longer restores the base surface when Quick Controls or an unrelated activity owns Main.
- Notification body text and OTP detection no longer grant critical interruption priority. Only alarm/emergency categories enter that path. Source authenticity still needs platform verification.

Outstanding integration work

- Activity minimization and explicit restoration through a complete active-session selector.
- Shared Playground and overlay gesture entry points.
- Reading anchors and pending-content updates.
- Reply focus, interruption restoration and source-removal races.
- Accessibility focus lifetime and independently bounded overlay input proof.
