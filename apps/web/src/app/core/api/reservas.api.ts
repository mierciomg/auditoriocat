export type TipoSolicitacao = 'INTERNA' | 'EXTERNA';

export type Periodo = 'MANHA' | 'TARDE' | 'NOITE' | 'INTEGRAL';

export type StatusReserva = 'PENDENTE' | 'APROVADA' | 'REPROVADA' | 'CANCELADA';

export interface ReservaResponse {
id: number;
tipoSolicitacao: TipoSolicitacao;
status: StatusReserva;

instituicao?: string | null;
responsavel: string;
email: string;
telefone?: string | null;

finalidade: string;

// "YYYY-MM-DD"
  dataEvento: string;
dataFim?: string | null;

periodo: Periodo;

observacoes?: string | null;

// decisão (se existir no backend)
  justificativa?: string | null;

// =========================
  // ANEXO (quando backend disponibilizar)
  // =========================
  anexoUrl?: string | null;  // ex.: https://.../api/reservas/{id}/anexo
  anexoNome?: string | null; // ex.: documento.pdf
}

export interface ReservaPageResponse {
content: ReservaResponse[];
page: number;
size: number;
totalElements: number;
totalPages: number;
}

export interface ReservaCreatePayload {
tipoSolicitacao: TipoSolicitacao;
instituicao: string;
responsavel: string;
email: string;
telefone: string;

dataEvento: string; // "YYYY-MM-DD"
  dataFim?: string | null;

periodo: Periodo;

finalidade: string;
observacoes?: string | null;

// Se você já está enviando termoId/aceiteTermo no calendário, mantenha no payload lá.
}

/**
* Contrato que bate com seu controller:
* aprovar/reprovar recebem DecisaoRequest com justificativa.
*/
export interface DecisaoRequestPayload {
justificativa: string;
}
