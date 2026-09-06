// sockjs-client asume un entorno Node y referencia `global` directamente.
// El bundler del dev-server (basado en Vite/rolldown) no lo define en el navegador.
(globalThis as any).global ??= globalThis;
