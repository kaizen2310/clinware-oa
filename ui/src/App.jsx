import { useCallback, useEffect, useRef, useState } from 'react';
import { clear, getState, pop, push } from './api.js';

const CANONICAL_INT_RE = /^(0|-?[1-9][0-9]*)$/;
const MIN_INT64 = -9223372036854775808n;
const MAX_INT64 = 9223372036854775807n;

function validateInt64String(raw) {
  if (raw === '') {
    return 'Enter an integer value to push.';
  }
  if (!CANONICAL_INT_RE.test(raw)) {
    return 'Use a canonical integer (no spaces, +, decimals, "-0", or leading zeros).';
  }
  const n = BigInt(raw);
  if (n < MIN_INT64 || n > MAX_INT64) {
    return 'Value must be between -9223372036854775808 and 9223372036854775807.';
  }
  return null;
}

const EMPTY_STATE = { items: [], size: 0, top: null, min: null };

export default function App() {
  const [stack, setStack] = useState(EMPTY_STATE);
  const [input, setInput] = useState('');
  const [loadingInitial, setLoadingInitial] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [lastPopped, setLastPopped] = useState(null);

  const inputRef = useRef(null);
  const inFlightRef = useRef(false);

  const syncFromServer = useCallback(async () => {
    try {
      const s = await getState();
      setStack(s);
    } catch {
      // Keep existing state if background resync fails; primary error is already shown.
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    setLoadingInitial(true);
    getState()
      .then((s) => {
        if (!cancelled) {
          setStack(s);
          setError('');
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err.message || 'Failed to load stack state.');
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoadingInitial(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  async function runAction(action) {
    if (inFlightRef.current) return;
    inFlightRef.current = true;
    setBusy(true);
    setError('');
    try {
      await action();
    } catch (err) {
      setError(err.message || 'Operation failed.');
      await syncFromServer();
    } finally {
      inFlightRef.current = false;
      setBusy(false);
    }
  }

  async function handlePush(e) {
    e.preventDefault();
    if (inFlightRef.current) return;

    const validationError = validateInt64String(input);
    if (validationError) {
      setError(validationError);
      setFeedback('');
      inputRef.current?.focus();
      return;
    }

    const valueToPush = input;
    await runAction(async () => {
      const nextState = await push(valueToPush);
      setStack(nextState);
      setInput('');
      setFeedback(`Pushed ${valueToPush}.`);
    });
  }

  async function handlePop() {
    await runAction(async () => {
      const res = await pop();
      setStack(res.state);
      setLastPopped(res.popped);
      setFeedback(`Popped ${res.popped}.`);
    });
  }

  async function handleClear() {
    await runAction(async () => {
      const nextState = await clear();
      setStack(nextState);
      setLastPopped(null);
      setFeedback('Stack cleared.');
    });
  }

  const isEmpty = stack.size === 0;
  // API returns items bottom-first, top-last; render top-first.
  const displayItems = stack.items
    .map((value, index) => ({
      value,
      isTop: index === stack.items.length - 1,
      isMin: stack.min !== null && value === stack.min,
      depthFromBottom: index,
    }))
    .reverse();

  return (
    <main className="mx-auto min-h-screen max-w-2xl px-4 py-8 font-sans text-slate-900">
      <header className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight text-slate-950">Stack Inspector</h1>
        <p className="mt-1 text-sm text-slate-600">
          Signed 64-bit integer stack with O(1) minimum tracking.
        </p>
      </header>

      <section className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <form onSubmit={handlePush} noValidate className="flex flex-col gap-3 sm:flex-row sm:items-end">
          <div className="flex-1">
            <label htmlFor="stack-value" className="mb-1 block text-sm font-medium text-slate-700">
              Integer value (64-bit signed)
            </label>
            <input
              ref={inputRef}
              id="stack-value"
              name="value"
              type="text"
              inputMode="numeric"
              autoComplete="off"
              autoCorrect="off"
              autoCapitalize="none"
              spellCheck={false}
              enterKeyHint="done"
              value={input}
              onChange={(e) => {
                setInput(e.target.value);
                if (error) setError('');
              }}
              aria-invalid={error ? 'true' : 'false'}
              aria-describedby={error ? 'stack-error' : 'stack-hint'}
              placeholder="e.g. 42 or -9223372036854775808"
              className={`w-full rounded-lg border px-3 py-2 font-mono text-sm outline-none focus-visible:ring-2 focus-visible:ring-indigo-600 ${
                error ? 'border-red-500 bg-red-50/40' : 'border-slate-300 bg-white'
              }`}
            />
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="submit"
              disabled={busy || loadingInitial}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {busy ? 'Working…' : 'Push'}
            </button>
            <button
              type="button"
              onClick={handlePop}
              disabled={busy || loadingInitial || isEmpty}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
            >
              Pop
            </button>
            <button
              type="button"
              onClick={handleClear}
              disabled={busy || loadingInitial || isEmpty}
              className="rounded-lg border border-red-200 bg-red-50 px-4 py-2 text-sm font-medium text-red-700 hover:bg-red-100 disabled:cursor-not-allowed disabled:opacity-50"
            >
              Clear
            </button>
          </div>
        </form>

        <p id="stack-hint" className="mt-2 text-xs text-slate-500">
          Press Enter to push. Range: -9223372036854775808 to 9223372036854775807.
        </p>

        {error && (
          <div
            id="stack-error"
            role="alert"
            className="mt-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"
          >
            {error}
          </div>
        )}

        <div aria-live="polite" role="status" className="mt-3 min-h-6 text-sm text-slate-700">
          {!error && feedback && (
            <span className="inline-block rounded-md bg-emerald-50 px-2.5 py-1 text-emerald-800">
              {feedback}
            </span>
          )}
        </div>
      </section>

      <section className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
        <div className="rounded-xl border border-slate-200 bg-white p-3 shadow-sm">
          <div className="text-xs font-medium uppercase tracking-wide text-slate-500">Size</div>
          <div className="mt-1 font-mono text-lg font-semibold text-slate-900">{stack.size}</div>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-3 shadow-sm">
          <div className="text-xs font-medium uppercase tracking-wide text-slate-500">Top</div>
          <div className="mt-1 truncate font-mono text-lg font-semibold text-slate-900" title={stack.top ?? '—'}>
            {stack.top ?? '—'}
          </div>
        </div>
        <div className="rounded-xl border border-amber-200 bg-amber-50/60 p-3 shadow-sm">
          <div className="text-xs font-medium uppercase tracking-wide text-amber-800">Min</div>
          <div className="mt-1 truncate font-mono text-lg font-semibold text-amber-950" title={stack.min ?? '—'}>
            {stack.min ?? '—'}
          </div>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-3 shadow-sm">
          <div className="text-xs font-medium uppercase tracking-wide text-slate-500">Last Popped</div>
          <div className="mt-1 truncate font-mono text-lg font-semibold text-slate-900" title={lastPopped ?? '—'}>
            {lastPopped ?? '—'}
          </div>
        </div>
      </section>

      <section className="mt-6">
        <div className="mb-2 flex items-center justify-between">
          <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-600">
            Stack (Top to Bottom)
          </h2>
          <span className="text-xs text-slate-500">
            {isEmpty ? 'Empty' : `${stack.size} item${stack.size === 1 ? '' : 's'}`}
          </span>
        </div>

        <div className="rounded-b-xl border-2 border-t-0 border-slate-300 bg-slate-50/70 p-4">
          {loadingInitial ? (
            <p className="py-8 text-center text-sm text-slate-500">Loading stack…</p>
          ) : isEmpty ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Stack is empty. Push an integer to get started.
            </p>
          ) : (
            <ol className="flex flex-col gap-2">
              {displayItems.map((item) => (
                <li
                  key={item.depthFromBottom}
                  className={`flex items-center justify-between gap-3 rounded-lg border px-3 py-2.5 font-mono text-sm shadow-xs ${
                    item.isMin
                      ? 'border-amber-400 bg-amber-50 text-amber-950'
                      : item.isTop
                        ? 'border-indigo-300 bg-indigo-50 text-indigo-950'
                        : 'border-slate-200 bg-white text-slate-800'
                  }`}
                >
                  <span className="min-w-0 break-all font-semibold">{item.value}</span>
                  <span className="flex shrink-0 items-center gap-1.5 font-sans">
                    {item.isTop && (
                      <span className="rounded bg-indigo-600 px-2 py-0.5 text-[11px] font-bold tracking-wide text-white">
                        TOP
                      </span>
                    )}
                    {item.isMin && (
                      <span className="rounded bg-amber-500 px-2 py-0.5 text-[11px] font-bold tracking-wide text-white">
                        MIN
                      </span>
                    )}
                  </span>
                </li>
              ))}
            </ol>
          )}
        </div>
      </section>
    </main>
  );
}
