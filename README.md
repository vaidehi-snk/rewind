# Rewind

**Which delivery caused the extra ₹400 refund?** Rewind replays one synthetic order, compares two refund policies and isolates the events needed to reproduce the first disagreement.

![Rewind showing the duplicate at step three](docs/dashboard.png)

## Run locally

Use JDK 17 or 21 and Maven 3.9. The project also ran on JDK 23 locally. In IntelliJ, open the folder containing `pom.xml`, import Maven dependencies and run the main method in `Rewind.java`. From a terminal in the project root:

```sh
mvn clean verify
java -jar target/rewind-0.1.0.jar
```

Open [the dashboard](http://127.0.0.1:8080). Windows users with the packaged JAR can double-click `Run.cmd`. Stop with Ctrl+C. Saved examples live in the embedded H2 database under `data/` by default. Use one app instance per database file.

## Reproduce a duplicate

1. Open **Duplicate refund**. An order paid ₹1,000 has two legitimate refunds of ₹400 and ₹200. Delivery D3 retries R1. Counting every delivery reaches ₹1,000, so a check against the paid amount alone misses the error.
2. Check **Original step**. D3 points to D1. Click **Isolate cause** to remove unrelated D2. The two remaining deliveries still disagree by ₹400.
3. Restore the full trace. Under **Edit JSON**, change D3's refund ID to R3. Replay. The third refund now has its own identity and both totals agree.
4. Save a copy, rename it, restart the app and reopen it. Each save creates an independent copy. Deleting a saved replay removes its stored deliveries.

## Implementation

Spring MVC validates request DTOs. ReplayEngine keeps a per-request HashMap keyed by the business refund ID. A retry with the same amount is a duplicate, a changed amount is a conflict, and a new refund exceeding the balance is over the limit. Rejected refunds do not reserve an ID. All amounts use integer paise.

Replay takes expected O(n) time and O(n) space. Isolation drops the suffix after the first disagreement and attempts to remove each earlier event while preserving the trigger and decision. This takes O(n²) time. It gives a deletion-minimal example for these rules, with no guarantee of the shortest possible trace.

IncidentService uses Spring Data JPA and Hibernate to store the ordered input in `incidents` and `deliveries`. Retrieval recomputes the report under the current policy. List queries fetch a projection of ten summaries at a time. See the [code walkthrough](STUDY.md).

## HTTP API

Use [examples.http](examples.http) or POST [duplicate.json](duplicate.json) as application/json. Each trace has 1–500 events. IDs accept 1–64 letters, digits, underscores or hyphens. Amounts range from 1 to 1,000,000,000 paise.

| Method | Route | Result |
| --- | --- | --- |
| POST | /api/replay | Compare totals and return the first differing step, zero when policies agree |
| POST | /api/isolate | Return reduced input or the original trace when policies agree |
| POST | /api/incidents | Save input and return 201 with the generated ID |
| GET | /api/incidents?page=0 | Return summaries, newest first, and hasNext |
| GET | /api/incidents/{id} | Load the ordered trace and recompute its report |
| PATCH | /api/incidents/{id} | Rename with a JSON title of 1–70 nonblank characters |
| DELETE | /api/incidents/{id} | Delete that copy and its deliveries, return 204 |

Malformed requests return 400. Missing incidents return 404. Input errors include a message. Duplicate and conflict decisions are successful simulation results.

## Optional MySQL 8.4

Create an empty database named `rewind` and a local database user with permissions limited to this schema, including DDL for Hibernate's development schema updates. In IntelliJ's run configuration set these environment variables locally. Keep credentials out of version control.

| Variable | Value |
| --- | --- |
| SPRING_PROFILES_ACTIVE | mysql |
| REWIND_USER | Your database username |
| REWIND_PASSWORD | Your database password |
| REWIND_URL | Optional, defaults to jdbc:mysql://127.0.0.1:3306/rewind |

The automated suite uses isolated in-memory H2. To check MySQL separately, run the app with the profile above, save a replay, rename it, restart the application and verify step 3 still points to step 1. Delete the test copy and verify it disappears.

## Scope

Local educational simulator for synthetic data. No money moves. Deduplication applies within one trace. Saving the same trace twice creates two records. The app has no authentication or cross-request payment guarantees. Keep it on loopback. The GitHub Actions workflow runs Maven verification on pushes and pull requests.
