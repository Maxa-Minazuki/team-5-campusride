import { useCallback, useEffect, useState } from 'react';

/**
 * Loads data on mount and whenever deps change. "loading" is derived from whether the
 * stored result belongs to the current deps, so no state is reset synchronously inside
 * the effect, and a slow old response never overwrites a newer one.
 */
export function useAsync(loader, deps) {
  const [version, setVersion] = useState(0);
  const key = JSON.stringify([...deps, version]);
  const [state, setState] = useState({ key: null, data: null, error: null });

  useEffect(() => {
    let current = true;
    loader()
      .then((data) => current && setState({ key, data, error: null }))
      .catch((error) => current && setState({ key, data: null, error }));
    return () => {
      current = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  const setData = useCallback((data) => setState((s) => ({ ...s, data })), []);
  const loading = state.key !== key;
  // While reloading, keep showing the previous data instead of flashing an empty screen.
  return { data: state.data, error: loading ? null : state.error, loading, reload, setData };
}
