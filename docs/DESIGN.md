# Long Shot: DKU Edition – Design

## Rules (enforced in `DiveService`)

| Rule | How |
|---|---|
| Same 7 prompts for everyone each day | `DailySchedule`: shuffle all prompts with a `Random` seeded by the date. Topic caps: at most 2 faculty prompts, 1 of every other topic. Avoids yesterday's prompts. |
| 25 s per prompt | A `DiveEntry` row with `startedAt` is saved when the prompt is first shown. A guess counts until `startedAt + 25 s + 1.5 s grace`. After that the prompt is closed with 0 points. Reloading resumes the same timer. |
| Wrong guesses are free | Counted (`wrongGuesses`); the prompt stays open. |
| First valid answer locks the prompt | `finishedAt` is set, and later guesses are refused. `@Version` optimistic locking blocks double submits. |
| No answer twice in one run | A `HashSet` of answer ids already used in other prompts that day. |
| Prompts in order | Prompt *n* can only start when 1…n-1 are finished. |
| Only today counts | Past days are playable as **practice** (`practice = true`): never on the leaderboard. They can be reset. |
| One daily run per day | Unique constraint `(player, game_day, mode, run_no, prompt_index)`; a run is a `RunKey` (DAILY / PRACTICE / FREE + run number). |
| Free play: unlimited runs | Each FREE run picks 7 random prompts (seeded by player + run number, so a reload shows the same set, avoiding the previous run's prompts). "New run" starts the next number immediately. Best run goes on its own board; daily boards are unaffected. |

## Answer matching (`AnswerIndex`, `TextNormalizer`)

* A key is the text decomposed (Unicode), with accents dropped, lower-cased, "&" turned into "and", and only letters and digits kept. "Mid-Autumn" = "mid autumn" = "midautumn". Chinese characters are kept.
* Generated spellings: no "DKU"/"The" prefix; no "Lab"/"Group"/"Club"/"Water Town"/"Ancient Town"/"Holiday"/"Break" suffix; no trailing year; the part before a colon; an acronym in brackets (HEMA, SMIIP); Men's/Women's for (M)/(W); people's names in either order. `aliases.csv` adds common names (e.g. 周庄, MixC, Chinese New Year).
* Filler around a typed answer is ignored: leading "DKU"/"Duke Kunshan"/"The", trailing "club"/"team"/"lab"/"society"... ("DKU volleyball club" works).
* An answer that fits several entries (e.g. "Volleyball" = men's or women's club) is accepted. It counts as the candidate with the fewest points that is not already used in the run, so a vague answer never out-scores a precise one.
* Lookup: `Collections.binarySearch` on a sorted `ArrayList` of keys (O(log n)), then a `HashMap` key → id.
* Typos: if nothing matches exactly, one unambiguous key within edit distance 1 (5+ characters) or 2 (12+ characters) is accepted and marked "typo forgiven".
* **Word-level fallback** (`WordIndex`): when the whole text is not a known spelling, it is compared word by word.
  * Words may come in any order, and unimportant ones may be left out: "climbing wall" or "wall climbing" means Indoor Climbing Wall, and "tennis courts" means Outdoor Tennis Courts.
  * The rule: every meaningful typed word must belong to the answer, and **exactly one** answer of the prompt may fit. Vague words that fit several answers ("court", "museum", "lab") are refused.
  * Words are compared with plurals reduced ("courts" = "court"). A word of 4+ letters may be the start of a longer one ("climb", "admin"). A small typo is allowed if the first letter matches.
  * Filler ("club", "team", "lab", "festival", "professor"...) may be typed or left out. One stray word is tolerated next to two matching ones ("rock climbing wall").
  * A handful of everyday alternatives are mapped: soccer = football, gym = gymnasium, ping pong = table tennis, centre = center.
  * Generic place nouns ("hall", "museum", "park") don't count on their own.
  * If several answers fit, the one whose remaining words are all omittable wins ("Zu Chongzhi" means Zu Chongzhi Center, not one of its labs).
  * Faculty: the typed words must include part of the family name. "Bacon" or "Prof. Bacon" is accepted; "Benjamin" or "Chen" alone is not.

## Scoring (`answer_points.csv`, `RatedAnswer`)

Every (prompt, answer) pair has a fixed number of points, stored in `src/main/resources/seed/answer_points.csv` (`prompt_id,answer_id,points,answer`, 778 rows). The tier follows from the points:

| points | tier |
|---:|---|
| 10 | Obvious |
| 20 | Common |
| 40 | Solid |
| 60 | Sharp |
| 80 | Obscure |
| 100 | Long Shot |

* The values were generated once, on 2026-12-09, from the earlier rarity formula with no player data. Then the formula was removed. To change an answer's value, edit the CSV.
* `Catalog` loads the table into a `HashMap` prompt id → (answer id → points). At startup it checks three things: every answer of every prompt has a row, every value is one of the six above, and no row names an unknown prompt or answer. A bad table stops the app instead of scoring 0.
* `Prompt.points(id)` is an O(1) lookup, and `Tier.fromPoints` turns the value into its tier.
* The same answer always scores the same, for every player, on every day. Points are also stored with each answer in `DiveEntry`.
* After each prompt the player sees the answer, its tier and its points. When every answer of a prompt has the same value, the game says so.

## Data structures

| Structure | Where | Why / complexity |
|---|---|---|
| `ArrayList` | prompt answer pools, catalog entries, sorted alias keys, schedule shuffle | ordered, O(1) index access; sorted copy for binary search |
| `Collections.binarySearch` | `AnswerIndex.lookup`; `WordIndex` prefix search | O(log n) exact answer lookup; O(log V + k) for words starting with "climb" |
| `HashMap` **inverted index** | `WordIndex.postings`: word → ids of the answers containing it | O(1) per typed word; candidates by intersecting `LinkedHashSet`s |
| `HashMap` | id → entry, key → id, prompt → answer → points, leaderboard aggregation, topic caps | O(1) lookups |
| `HashSet` | answers used in today's run, collection ownership, unique ids at load, yesterday's prompts | O(1) membership, no duplicates |
| `LinkedHashMap` / `LinkedHashSet` | prompts in CSV order, alias spellings in insertion order | predictable iteration |
| `ArrayDeque` as **queue** | `DivePlayer.queue`: prompts still to play | FIFO, O(1) offer/poll/peek |
| `ArrayDeque` as **stack** | `GuessHistory`: this prompt's wrong guesses, newest first | LIFO, O(1) push/pop |
| `LinkedList` | `RecentFeed`: last 8 finds in the collection | O(1) addFirst/removeLast |
| `PriorityQueue` | `TopK`: top 10 on each leaderboard | min-heap, O(n log k) |
| `TreeSet` | leaderboard ranking (score desc, name, id); `headSet(me).size()` gives your rank | O(log n) insert, sorted order |
| `EnumMap` | answers grouped by tier, collection progress by category | compact, ordered by enum |

## Interface and motion

All motion is plain CSS in `src/main/frontend/themes/long-shot/styles.css`, with no animation library. Java only sets classes and a few CSS variables:

* **Progress track:** `DivePlayer` builds the 7 nodes once and then only changes their classes (`is-upcoming` → `is-current` → `is-done tier-*`), so colours, glow and scale transition smoothly. The connecting fill is one element scaled by `--p` = finished / 6.
* **Count-up numbers:** `--score` is a registered `@property` integer. It is animated from 0 by a keyframe, or transitioned when it changes, and printed with `counter()`. The score HUD, the reveal, the result ring, the share card, the leaderboard, the archive and the collection all use this. The result ring is a `conic-gradient` driven by a registered `--ring` number.
* **Results sequence:** the ring fills and the number counts up (0.3 to 2.2 s); the run label pops in; the HUD nodes settle one by one; the share card squares appear; then the answer rows slide in with staggered `--i` delays, and their tier badges follow.
* **Accordion:** the toggle is a native `<button>` with `aria-expanded`. The panel animates `grid-template-rows: 0fr → 1fr`, so it needs no height measuring, and closed content is `visibility: hidden` so keyboard users cannot reach it.
* **Background and navigation:** a fixed decorative layer (`Ui.ambient()`) holds three slowly drifting radial lights and 14 particles. Only `transform` and `opacity` are animated. Every `.page` fades and slides in on navigation. The active side-nav item gets a sliding glow bar.
* **Accessibility:** `prefers-reduced-motion: reduce` turns off every animation and transition. Count-ups then show their final value immediately. Numbers drawn by CSS counters also carry an `aria-label`.
* **Share card:** visual only. The **Copy result** button copies exactly `DiveService.shareText(...)`, which is also shown as selectable text under the card.

## Tests (36)

* **AnswerIndexTest (12):**
  * data loads; case, punctuation and spacing; generated aliases; Chinese alias; name order;
  * natural club phrasings; ambiguous answers list every candidate; typo tolerance; sorted keys for binary search;
  * words in any order with unimportant words left out; vague answers still refused; faculty need the family name.
* **AnswerPointsTest (5):** every answer of every prompt has valid points (778 pairs); known values (Indoor Climbing Wall 40, Benjamin Bacon 60); points → tier; answers grouped by tier in tier order; tier distribution printed for every prompt.
* **DiveServiceTest (12):**
  * two players, same prompt, different answers → different scores;
  * wrong guesses keep the prompt open;
  * timeout after 25 s → 0;
  * reloading keeps the timer;
  * prompts must be played in order;
  * no answer reuse;
  * a vague answer counts as an unused candidate;
  * daily vs practice rules;
  * a full run feeds the leaderboard and the collection;
  * free play: unlimited runs with new prompts, stable across reloads;
  * registration validation and BCrypt.
* **DailyScheduleTest (3):** deterministic; 7 distinct prompts within topic caps over 60 days; days differ.
* **StructuresTest (3)** and **LeaderboardRankingTest (1):** `TopK`, `GuessHistory`, `RecentFeed`, `TreeSet` rank.
