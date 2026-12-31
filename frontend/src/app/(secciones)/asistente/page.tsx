import Cabecera from '@/components/Cabecera/Cabecera';
import ChatAsistente from '@/components/ChatAsistente/ChatAsistente';

export default function AsistentePage() {
  return (
    <>
      <Cabecera activa="asistente" />
      <ChatAsistente />
    </>
  );
}
