import styles from './DespertandoServidor.module.css';

interface Props {
  sinRespuesta: boolean;
  onReintentar: () => void;
}

export default function DespertandoServidor({ sinRespuesta, onReintentar }: Props) {
  return (
    <main className={styles.pantalla}>
      <div className={styles.tarjeta} role="status">
        {sinRespuesta ? (
          <>
            <h1 className={styles.titulo}>El servidor no responde</h1>
            <p className={styles.texto}>
              Probamos durante unos minutos y no hubo respuesta. Tus datos están guardados: volvé a intentar en un rato.
            </p>
            <button type="button" className={styles.boton} onClick={onReintentar}>
              Reintentar
            </button>
          </>
        ) : (
          <>
            <div className={styles.barra} aria-hidden><span /></div>
            <h1 className={styles.titulo}>Despertando el servidor</h1>
            <p className={styles.texto}>
              UTN Tracker usa un servidor gratuito que se apaga cuando nadie lo usa. Suele tardar
              cerca de un minuto en volver, y la página se abre sola cuando esté listo.
            </p>
          </>
        )}
      </div>
    </main>
  );
}
