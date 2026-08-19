import { useCallback, useEffect, useRef, useState } from 'react';

interface AsyncState<T> {
  data: T | null;
  loading: boolean;
  error: unknown;
}

/**
 * Runs an async loader and tracks its three states, which is the shape almost every
 * page in this application needs.
 *
 * Results from a superseded call are discarded: filters and pagination fire a new
 * request on every keystroke or click, and without this an earlier, slower response
 * could land after a later one and overwrite the table with stale rows.
 *
 * @param loader  the request to run; must be stable (wrap it in `useCallback`)
 * @param enabled set to false to hold off, e.g. until an id is known
 */
export function useAsync<T>(loader: () => Promise<T>, enabled = true) {
  const [state, setState] = useState<AsyncState<T>>({
    data: null,
    loading: enabled,
    error: null,
  });

  const requestId = useRef(0);
  const mounted = useRef(true);

  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  const run = useCallback(async () => {
    if (!enabled) {
      setState({ data: null, loading: false, error: null });
      return;
    }

    const current = ++requestId.current;
    setState((previous) => ({ ...previous, loading: true, error: null }));

    try {
      const data = await loader();
      if (mounted.current && current === requestId.current) {
        setState({ data, loading: false, error: null });
      }
    } catch (error) {
      if (mounted.current && current === requestId.current) {
        setState({ data: null, loading: false, error });
      }
    }
  }, [loader, enabled]);

  useEffect(() => {
    void run();
  }, [run]);

  return { ...state, reload: run };
}
