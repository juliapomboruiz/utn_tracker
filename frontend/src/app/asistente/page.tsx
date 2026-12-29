import NavTabs from '@/components/NavTabs/NavTabs';
import ChatAsistente from '@/components/ChatAsistente/ChatAsistente';

export default function AsistentePage() {
  return (
    <>
      <NavTabs active="asistente" />
      <ChatAsistente />
    </>
  );
}
