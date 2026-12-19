# Submission

**Name:** Shreeparth Sanjay Torawane

**College:** Vishwakarma Institute of Technology, Pune

**Email:** shreeparthtorawane@gmail.com

## 1. Status

**What works:**
- **Backend (`api/`):** Implemented `MinStack` from scratch using plain `long[]` arrays (no `java.util` collections) with $O(1)$ `pop`, `peek`, `min`, `size`, `isEmpty`, and amortized $O(1)$ `push`. Implemented all six `/api/stack` endpoints (`GET`, `POST /push`, `POST /pop`, `GET /peek`, `GET /min`, `DELETE`), strict string-only 64-bit validation (`400 INVALID_VALUE`), empty-stack checks (`409 STACK_EMPTY`), and request synchronization. All 13 backend tests (`MinStackTest`: 7, `StackResourceTest`: 6) pass via `mvnw.cmd test`.
- **Frontend (`ui/`):** Implemented `api.js` and `App.jsx` with React + Tailwind CSS v4. Supports validated 64-bit `Push` (Enter submits), `Pop` (showing the popped value and a `Last Popped` readout), `Clear`, top-to-bottom stack rendering with `TOP` and `MIN` highlights, `Size`/`Top`/`Min` metrics, disabled buttons when empty or busy, and error/status banners. Verified both `npm run build` and live requests through the Vite proxy (`localhost:5173`) to Quarkus (`localhost:8080`).

**What doesn't / What I would do with more time:**
- State is strictly in-memory, so restarting Quarkus resets the stack. With more time I would add optional persistence or snapshot export/import.
- There are no automated UI tests (Vitest / Playwright) yet—frontend behavior was verified manually in the browser and via production build + API smoke checks.
- I would also add dedicated `Peek` and `Min` action buttons in the UI if testing those two GET endpoints directly from the page is useful alongside the live metric cards.

## 2. Problems found in the starter code

| # | What was wrong | How you found it | How you fixed it |
|---|---|---|---|
| 1 | `%dev.quarkus.http.port=8090` in `api/src/main/resources/application.properties` mismatched `ui/vite.config.js` proxying `/api` to `8080`. | Checked both config files while setting up dev mode. | Changed `%dev.quarkus.http.port` to `8080`. |
| 2 | `PushRequest.value` was `int`, breaking 64-bit values and string-only validation. | Read `PushRequest.java` against the `README.md` API contract. | Updated `PushRequest.value` to `String` and parsed raw JSON in `StackResource.push` via `JsonNode` to reject JSON numbers. |
| 3 | `StackState` used `long[]` and `Long`, serializing stack values as JSON numbers instead of strings. | Read `StackState.java` and compared its JSON output shape with `README.md`. | Changed `items`, `top`, and `min` to `String[]`/`String` using `Long.toString(...)`. |
| 4 | `GlobalExceptionMapper` caught all `Exception`s and returned `500 INTERNAL_ERROR`, turning malformed JSON or JAX-RS status errors into 500s. | Read `GlobalExceptionMapper.java` while checking how invalid payloads are handled. | Mapped `JsonProcessingException` to `400 INVALID_VALUE` and returned `wae.getResponse()` for `WebApplicationException`. |
| 5 | `ui/src/api.js` converted input with `Number(input)` (sending JSON numbers and rounding `9223372036854775807` to `9223372036854776000`) and called `res.json()` unconditionally. | Inspected `api.js` and verified `Number()` precision loss in Node. | Sent `{ value: String(value) }`, read response text before `JSON.parse`, and implemented `pop`, `peek`, `min`, and `clear`. |
| 6 | `ui/src/App.jsx` rendered `items` bottom-first and put the `TOP` badge on `i === 0`. | Checked `App.jsx` against the contract (`items` is bottom-first, top-last). | Reversed the rendered list so the top element is at the top with the `TOP` badge. |

## 3. Design decisions

- **Parallel `mins[]` array vs. compressed `(min, count)` stack:** I stored a parallel `long[] mins` array matching `long[] values`, where `mins[size]` holds `Math.min(value, mins[size - 1])`. The trade-off is an extra 8 bytes per element even when the minimum doesn't change, but it keeps `push` and `pop` branch-free, $O(1)$, and easy to resize alongside `values[]`.
- **Dynamic growth and shrink hysteresis:** Arrays start at capacity `16`, double when full (clamping near `Integer.MAX_VALUE`), and halve only when `size <= capacity / 4` (down to `16`). Shrinking at `1/4` instead of `1/2` avoids $O(n)$ resize thrashing if someone repeatedly pushes and pops at a power-of-2 boundary.
- **Coarse `synchronized (stack)` locking:** All `MinStack` methods are `synchronized`, and `StackResource` (plus `StackState.of(stack)`) locks on `stack` across compound operations like `pop()` + building `StackState`. A `ReentrantReadWriteLock` would let concurrent `GET`s run in parallel, but coarse `synchronized` eliminates torn snapshots cleanly for a single in-memory stack.
- **Rejecting Jackson coercion and `415` traps in `POST /push`:** Using `public String value` in a DTO wasn't enough because Jackson coerces JSON `{"value": 42}` into `"42"` instead of rejecting non-strings. I accepted `String rawBody`, parsed with `ObjectMapper` (`FAIL_ON_TRAILING_TOKENS`), checked `valueNode.isTextual()`, matched `\A(0|-?[1-9][0-9]*)\z`, and parsed with `Long.parseLong`. I also removed `@Consumes(MediaType.APPLICATION_JSON)` from `push` so a `POST /push` with a missing body and no `Content-Type` still returns `400 INVALID_VALUE` rather than `415`.
- **Client validation and rapid-click safety:** The UI validates canonical integers with `BigInt` (`[-9223372036854775808n, 9223372036854775807n]`) before sending, blocks overlapping mutations with an in-flight ref (`inFlightRef`) + disabled buttons while busy, and calls `getState()` after any failed request so the screen stays synced with the server.

## 4. AI usage

- **Tools used:** Antigravity coding assistant (Gemini).
- **Where AI helped:** Auditing the starter repo against `README.md`, scaffolding `MinStack`, implementing the REST endpoints and React UI, and expanding `MinStackTest` and `StackResourceTest`.
- **Where the AI was wrong or incomplete, and how I noticed:**
  - The first regex generated in `StackResource` used `^(0|-?[1-9][0-9]*)$`. When reviewing edge cases, I saw that Java's `Pattern` `$` matches before a trailing `\n` (`"42\n"`), so I changed the anchors to `\A...\z` and added a `"42\n"` test case.
  - Running `./make.sh` in Windows PowerShell didn't execute the Bash script, which caused Vite (`npm run dev`) to log `ECONNREFUSED` on `/api/stack` until I started `.\mvnw.cmd quarkus:dev` in a second terminal as noted in `README.md`.
  - When reviewing the REST endpoints for hidden edge cases, I also had to make sure `StackResource.push` wouldn't rely on default Jackson string coercion for `{"value": 42}` or let class-level `@Consumes` turn an empty-body `POST` without `Content-Type` into a `415` instead of `400 INVALID_VALUE`.
