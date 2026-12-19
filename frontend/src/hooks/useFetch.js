import { useCallback, useEffect, useRef, useState } from 'react';
import { getErrorMessage } from '../utils/format';

/**
 * Runs an async loader and tracks loading / error / data, so pages handle all three states.
 * `deps` decide when it runs again. `reload()` runs it manually (after a delete, status change, ...).
 */
export default function useFetch(loader, deps = []) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const latest = useRef(0);
  const loaderRef = useRef(loader);
  loaderRef.current = loader;

  const run = useCallback(async (silent = false) => {
    const ticket = ++latest.current;
    if (!silent) setLoading(true);
    setError(null);
    try {
      const result = await loaderRef.current();
      if (ticket === latest.current) setData(result);
    } catch (err) {
      if (ticket === latest.current) setError(getErrorMessage(err));
    } finally {
      if (ticket === latest.current) setLoading(false);
    }
  }, []);

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { run(); }, deps);

  return { data, loading, error, reload: () => run(true), setData };
}
