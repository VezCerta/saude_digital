// Compara textos ignorando acentos e maiúsculas ("jose" encontra "José")
export function semAcento(texto: string | null | undefined): string {
  return (texto ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

export function apenasDigitos(texto: string | null | undefined): string {
  return (texto ?? '').replace(/\D/g, '');
}
