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
| Only today counts | Past days are playable as **practice** (`practice = true`): never on the leaderboard and not used for crowd statistics. They can be reset. |
| One daily run per day | Unique constraint `(player, game_day, mode, run_no, prompt_index)`; a run is a `RunKey` (DAILY / PRACTICE / FREE + run number). |
| Free play: unlimited runs | Each FREE run picks 7 random prompts (seeded by player + run number, so a reload shows the same set, avoiding the previous run's prompts). "New run" starts the next number immediately. Best run goes on its own board; daily boards are unaffected. |

## Answer matching (`AnswerIndex`, `TextNormalizer`)

* A key is the text decomposed (Unicode), with accents dropped, lower-cased, "&" turned into "and", and only letters and digits kept. "Mid-Autumn" = "mid autumn" = "midautumn". Chinese characters are kept.
* Generated spellings: no "DKU"/"The" prefix; no "Lab"/"Group"/"Club"/"Water Town"/"Ancient Town"/"Holiday"/"Break" suffix; no trailing year; the part before a colon; an acronym in brackets (HEMA, SMIIP); Men's/Women's for (M)/(W); people's names in either order. `aliases.csv` adds common names (e.g. 周庄, MixC, Chinese New Year).
* Filler around a typed answer is ignored: leading "DKU"/"Duke Kunshan"/"The", trailing "club"/"team"/"lab"/"society"... ("DKU volleyball club" works).
* An answer that fits several entries (e.g. "Volleyball" = men's or women's club) is accepted. It counts as the most common candidate not already used in the run, so a vague answer never out-scores a precise one.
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

## Scoring (`RarityScorer`, `FamiliarityPrior`)

An answer is rare when few people would give it. For each answer *a* in a prompt with *n* answers:

```
share(a) = (crowd(a) + K · prior(a)) / (crowdTotal + K)      K = max(20, 2n) pseudo-answers
ratio(a) = share(a) · n                                       1.0 = an even split
tier     = TreeMap.floorEntry(ratio)
```

| ratio | tier | points |
|---|---|---:|
| ≥ 2.5 | Obvious | 10 |
| 1.5 – 2.5 | Common | 20 |
| 0.9 – 1.5 | Solid | 40 |
| 0.5 – 0.9 | Sharp | 60 |
| 0.25 – 0.5 | Obscure | 80 |
| < 0.25 | Long Shot | 100 |

* **crowd(a)** is how many earlier players gave *a* to this prompt in daily runs, on any day. The player's own answers don't count.
* **prior(a)** ∝ e^((50 − s)/10), where *s* is a deterministic 0–100 rarity score built from catalog data:
  * the DKU COLLECT formula 0.40·Scarcity + 0.30·Difficulty + 0.20·Newness + 0.10·Distinctiveness, where:
    * Scarcity is small categories and groups;
    * Difficulty is Haversine distance from campus, and event-only items;
    * Newness counts verified dates only;
    * Distinctiveness is a documented unique feature;
  * −10 for each other entry that names this one (at most −30). This is a small corpus-frequency signal, e.g. a lab page naming its PI;
  * faculty titles: −8 for each extra role (at most −24); +12 Visiting, +15 Adjunct, +10 research-only titles.
* With no players, the prior decides. As answers accumulate, real popularity takes over. K stops one or two players from flipping a tier.
* Points are stored when you answer, so your score never changes afterwards.
* After each prompt the player sees the counts, the smoothed share, the prior and the ratio that produced their points.
* The prior is a proxy, not a survey of what students know. Prompts with no distinguishing data, such as the 10 Social Sciences labs, give every answer the same value until people play. The game says so in that case.

## Data structures

| Structure | Where | Why / complexity |
|---|---|---|
| `ArrayList` | prompt answer pools, catalog entries, sorted alias keys, schedule shuffle | ordered, O(1) index access; sorted copy for binary search |
| `Collections.binarySearch` | `AnswerIndex.lookup`; `WordIndex` prefix search | O(log n) exact answer lookup; O(log V + k) for words starting with "climb" |
| `HashMap` **inverted index** | `WordIndex.postings`: word → ids of the answers containing it | O(1) per typed word; candidates by intersecting `LinkedHashSet`s |
| `HashMap` | id → entry, key → id, crowd counts, leaderboard aggregation, topic caps, mention counts | O(1) lookups |
| `HashSet` | answers used in today's run, collection ownership, unique ids at load, yesterday's prompts | O(1) membership, no duplicates |
| `LinkedHashMap` / `LinkedHashSet` | prompts in CSV order, scored pool in pool order, alias spellings in insertion order | predictable iteration |
| `ArrayDeque` as **queue** | `DivePlayer.queue`: prompts still to play | FIFO, O(1) offer/poll/peek |
| `ArrayDeque` as **stack** | `GuessHistory`: this prompt's wrong guesses, newest first | LIFO, O(1) push/pop |
| `LinkedList` | `RecentFeed`: last 8 finds in the collection | O(1) addFirst/removeLast |
| `PriorityQueue` | `TopK`: top 10 on each leaderboard | min-heap, O(n log k) |
| `TreeSet` | leaderboard ranking (score desc, name, id); `headSet(me).size()` gives your rank | O(log n) insert, sorted order |
| `TreeMap` | ratio → tier (`floorEntry`) | O(log n) band lookup |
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
* **RarityScorerTest (5):** tier bands; rarer prior never scores fewer points; crowd popularity makes an answer Obvious; one answer can't swing a large pool; tier distribution printed for every prompt.
* **DiveServiceTest (9):**
  * two players, same prompt, different answers → different scores;
  * wrong guesses keep the prompt open;
  * timeout after 25 s → 0;
  * reloading keeps the timer;
  * prompts must be played in order;
  * no answer reuse;
  * daily vs practice rules;
  * a full run feeds the leaderboard and the collection;
  * registration validation and BCrypt.
* **DailyScheduleTest (3):** deterministic; 7 distinct prompts within topic caps over 60 days; days differ.
* **StructuresTest (3)** and **LeaderboardRankingTest (1):** `TopK`, `GuessHistory`, `RecentFeed`, `TreeSet` rank.
