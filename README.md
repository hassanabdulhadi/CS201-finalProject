# Long Shot: DKU Edition

**An unofficial daily trivia game about Duke Kunshan University. The rarer your valid answer, the more it scores.**
Student project for CS201. Not affiliated with or endorsed by Duke Kunshan University. No university logos are used.

* 7 prompts a day, the same for everyone (Asia/Shanghai date), e.g. *"Name a DKU research lab"*.
* 25 seconds per prompt, timed on the server (reloading doesn't pause it). Wrong guesses are free. Time out = 0.
* Points by rarity: Obvious 10 · Common 20 · Solid 40 · Sharp 60 · Obscure 80 · **Long Shot 100**. Max 700 per day.
* **Free play:** no waiting. Unlimited runs, each with 7 fresh random prompts; your best run has its own leaderboard.
* Pages: Today's run · Free play · Archive (practice any past day) · My Long Shots (collection) · Leaderboard · How it works.

Java 21, Spring Boot 3.5, Vaadin Flow 24.10.4 (UI in Java, CSS only for styling), H2 + Spring Data JPA, Maven.

## Run

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Open **http://localhost:8081** and create an account. It uses port 8081 so it can run next to DKU COLLECT on 8080; change it with `PORT=9090`.
Progress is saved in `./data/longshot.mv.db`. Delete `data/` to reset.

## Test

```bash
./mvnw test      # 36 tests
```

## Answers

The 447 answers are the researched DKU COLLECT data set (`src/main/resources/seed/*.csv`): faculty, labs and centers, campus buildings, sports facilities, sport clubs, student clubs, Kunshan/Suzhou/Shanghai places, calendar events, traditions and graduate programs. They come from public DKU pages and OpenStreetMap, researched on 2026-12-08, and each one links its source. Nothing is invented. Items that could not be fully confirmed are shown as "needs review". Prompts are defined in `prompts.csv`, extra spellings in `aliases.csv`.

See [docs/DESIGN.md](docs/DESIGN.md) for the scoring model, data structures and rules.

## Notes

* Vaadin is pinned to 24.10.4 because later 24.x patches add a commercial license check that blocks offline startup.
* The genre (rarity-scored daily answers) is common. Name, scoring model, tiers, look and content are original to this project.
