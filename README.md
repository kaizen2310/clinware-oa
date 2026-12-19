# Clinware SWE Intern Assessment: Stack Inspector

**Time: 60 minutes of work + 15 minutes for setup and submission.** Submissions close **75 minutes after the start time in your email**, and late submissions are not accepted. AI tools (ChatGPT, Copilot, Cursor, Claude, ...) are allowed.

## What you are building

A small full-stack app for working with a stack of signed 64-bit integers:

- a **Quarkus (Java 21) API** that owns the stack, in `api/`
- a **React UI** (Vite + Tailwind CSS) that shows the stack visually and lets a user operate it, in `ui/`

The starter code gives you project setup, a run script and a bare screen. **Most of the work is yours to write.** The starter code is not guaranteed to be correct: if something you didn't write misbehaves, finding and fixing it is part of the task.

## Prerequisites

- JDK 21 or newer
- (Maven is not needed: the project ships with the Maven wrapper `api/mvnw`)
- Node.js 20+

## Running

```bash
./make.sh          # starts the API and the UI; open the URL Vite prints (usually http://localhost:5173)
./make.sh test     # runs the backend tests
```

**Windows:** run `./make.sh` from **Git Bash** or **WSL**. Or start the two apps yourself in two terminals:

```bat
cd api
mvnw.cmd quarkus:dev
```

```bat
cd ui
npm install
npm run dev
```

Ports: the API listens on **8080**, the UI on **5173** (Vite picks the next free port if 5173 is busy). Free port 8080 before starting.

The provided tests fail until you implement `MinStack` and the endpoints. That is expected.

## Rules

1. **No built-in or third-party data structures for the stack.** Do not use `ArrayList`, `LinkedList`, `Stack`, `Deque`, `ArrayDeque`, `PriorityQueue` or anything else from `java.util` (or any library) to hold or order the stack's values. Plain Java arrays (`long[]`, `int[]`) are allowed. Write the storage, growth and min-tracking yourself in `MinStack.java` (helper classes are fine).
2. **Complexity:** `push`, `pop`, `peek`, `min` and `size` must be O(1). `push` may be amortised O(1). The stack has no fixed capacity.
3. **Values are signed 64-bit integers**, from -9223372036854775808 to 9223372036854775807. Every value must survive the round trip UI → API → UI exactly.
4. The API must give correct results when **several requests arrive at the same time**.
5. Keep the API contract below exactly. We test it automatically.

## Part 1: Backend (`api/`)

- Implement every method of `MinStack` (keep the public signatures).
- Implement every endpoint in the contract below in `StackResource`.

## Part 2: UI (`ui/`)

The screen must let a user:

- push a value (with input validation and a clear message for bad input)
- pop, and show which value was popped
- see the whole stack drawn as a vertical stack, **top at the top**, with the top element clearly marked
- see the current **minimum**, highlighted in the stack, and the **size**
- clear the stack
- see a clear message when an operation fails (for example, popping an empty stack)

The screen must always match what the server holds, even if the user clicks quickly or an operation fails.

**UI/UX quality:** the screen should be clean and easy to use. It doesn't need to be beautiful, but it shouldn't look broken or unfinished either. We look for a clear layout, a stack that actually looks like a stack, obvious feedback (loading, success, errors), buttons disabled when an action isn't possible, and sensible keyboard use (Enter pushes). Don't spend more than about 10 minutes on styling.

**Tailwind CSS v4 is already set up** in `ui/`: use utility classes (`className="rounded-lg bg-indigo-600 ..."`) directly in your JSX. You may use plain CSS instead, or add a UI component library if you prefer. The no-built-in-collections rule applies only to the backend stack, not to UI libraries.

## API contract

Base path: `/api/stack`. All bodies are JSON. **All stack values are sent and returned as JSON strings** (for example `"42"`, `"-7"`), never as JSON numbers.

A valid value string is a canonical decimal integer: an optional `-`, then digits, with no leading zeros, no spaces, no `+`, no decimal point and no exponent. `"0"` is valid, `"-0"` is not. It must be within the signed 64-bit range.

### State object

Returned by most endpoints:

```json
{
  "items": ["5", "2", "8"],
  "size": 3,
  "top": "8",
  "min": "2"
}
```

`items` is ordered **bottom first, top last**. For an empty stack: `"items": []`, `"size": 0`, `"top": null`, `"min": null`.

### Error object

```json
{ "error": "STACK_EMPTY", "message": "Cannot pop: the stack is empty" }
```

| `error` code    | HTTP status | When |
|-----------------|-------------|------|
| `INVALID_VALUE` | 400         | Body missing, value missing, value not a string, value not canonical, or out of 64-bit range |
| `STACK_EMPTY`   | 409         | `pop`, `peek` or `min` on an empty stack |

`message` is free text for humans.

### Endpoints

| Method | Path               | Request body        | Success response                       |
|--------|--------------------|---------------------|----------------------------------------|
| GET    | `/api/stack`       | none                | 200 + state                            |
| POST   | `/api/stack/push`  | `{"value": "42"}`   | 200 + state                            |
| POST   | `/api/stack/pop`   | none                | 200 + `{"popped": "42", "state": {...}}` |
| GET    | `/api/stack/peek`  | none                | 200 + `{"value": "42"}`                |
| GET    | `/api/stack/min`   | none                | 200 + `{"value": "7"}`                 |
| DELETE | `/api/stack`       | none                | 200 + state (empty)                    |

## What to submit

Zip the whole `stack-inspector/` folder **without** `node_modules/`, `ui/dist/` and `api/target/`, and upload it through the submission form linked in your email, selecting **Software Engineering Intern** as the role. Include a completed `SUBMISSION.md` (template provided). We use it in your technical interview, so be honest and specific.

**You can submit only once.** Your first submission is final, so check your zip (and that `SUBMISSION.md` is filled in) before you press Submit. Leave a few minutes for the upload.

## How you are assessed

- **Correctness**, checked by our own automated test suite (which is larger than the tests you are given)
- **Edge cases and robustness**, in both the API and the UI
- **Code quality**: clear, simple and well structured
- **Following the rules**: complexity, no built-in collections, the 64-bit contract
- **`SUBMISSION.md`**: what you found, what you decided, and how you used AI

Passing the provided tests is not the same as being correct. Test your work by running it.

Good luck!
