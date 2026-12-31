import estilos from './Aviso.module.css';

/** Mientras cargan las materias, o si no se pudieron cargar. */
export default function Aviso({ error, onReintentar }: { error: string | null; onReintentar: () => void }) {
  return (
    <main className={estilos.aviso}>
      {error
        ? <><p role="alert">No pudimos cargar tus materias. Si sigue pasando, cerrá sesión y volvé a entrar.</p>
            <button type="button" className="boton" onClick={onReintentar}>Reintentar</button></>
        : <p role="status">Cargando tus materias…</p>}
    </main>
  );
}
