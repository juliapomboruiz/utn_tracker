import type { Metadata } from 'next';
import Link from 'next/link';
import estilos from './privacidad.module.css';

export const metadata: Metadata = { title: 'Privacidad | UTN Tracker' };

export default function PrivacidadPage() {
  return (
    <main className={estilos.pagina}>
      <p><Link href="/" prefetch={false}>Volver a UTN Tracker</Link></p>
      <h1>Qué guardamos y para qué</h1>
      <p>UTN Tracker es un proyecto personal de una estudiante. No es un sitio oficial de la UTN, no tiene publicidad y no vende ni comparte tus datos con fines comerciales.</p>

      <h2>Tus datos</h2>
      <ul>
        <li><strong>Nombre y email:</strong> para identificar tu cuenta. No te mandamos mails.</li>
        <li><strong>Contraseña:</strong> guardamos una huella que no se puede revertir, no la contraseña.</li>
        <li><strong>Materias, notas y fechas de cursada:</strong> para mostrarte tu avance.</li>
        <li><strong>Cuántas preguntas le hacés por día al asistente:</strong> para respetar el límite diario. El texto de las preguntas no se guarda en nuestra base.</li>
      </ul>
      <p>Usamos una sola cookie, la que mantiene abierta tu sesión. Tu dirección IP se usa un rato en memoria para frenar a quien prueba contraseñas. Los servicios donde está publicada la app pueden registrarla por su cuenta.</p>

      <h2>El asistente</h2>
      <p>Cuando le preguntás algo, tu pregunta, las tres anteriores con sus respuestas y los datos de tu carrera que hagan falta se mandan a Gemini, de Google. No mandamos tu nombre ni tu email. Usamos la versión gratuita: <a href="https://ai.google.dev/gemini-api/terms">según sus condiciones</a>, Google puede usar esos textos para mejorar sus productos y personas de su equipo pueden leerlos. Por eso, no escribas datos personales. Si no lo usás, no se le manda nada.</p>

      <h2>Dónde están</h2>
      <p>La app funciona sobre Vercel, Render y Supabase, que guardan o procesan los datos en servidores fuera de Argentina. Al elegir una contraseña consultamos si ya se filtró en otros sitios: a ese servicio, Pwned Passwords, le llegan 5 caracteres de una huella, nunca la contraseña.</p>

      <h2>Tus derechos</h2>
      <p>Tus datos son tuyos. En <Link href="/cuenta">Mi cuenta</Link> podés ver los de tu cuenta y borrarla cuando quieras: se borra todo de la base en el momento. Para corregir tu nombre o tu email, o por cualquier duda, escribile a la autora: el contacto está en <a href="https://github.com/juliapomboruiz">su perfil de GitHub</a>.</p>
      <p>La ley 25.326 protege tus datos personales. Si creés que no se respetaron tus derechos, podés reclamar ante la <a href="https://www.argentina.gob.ar/aaip/datospersonales/derechos">Agencia de Acceso a la Información Pública</a>.</p>
    </main>
  );
}
