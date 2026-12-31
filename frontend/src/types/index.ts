export type Estado = 'PENDIENTE' | 'CURSANDO' | 'REGULAR' | 'APROBADA';

export type EstadoVisual = Estado | 'DISPONIBLE';

export interface Materia {
  id: number;
  nombre: string;
  anio: number;
  cuatrimestre: number;       // 0 = Anual, 1 = 1°C, 2 = 2°C
  esLibre: boolean;
  esConfigurable: boolean;
  correlativasCursar: number[];
  correlativasAprobar: number[];
  correlativasRendir?: number[]; // aprobadas para rendir (solo electivas)
  estado: Estado;
  nota: number | null;
  anioAcademico: number | null;
  cuatrimestreCursado: number | null;
  esElectiva: boolean;
  creditos: number;
  seDicta?: boolean;          // false = electiva que la facultad dejó de dictar
  excepcion: boolean;         // se registró sin cumplir correlatividades
}

export interface UpdateEstadoPayload {
  estado: Estado;
  nota?: number | null;
  anioAcademico?: number | null;
  cuatrimestreCursado?: number | null;
  excepcion?: boolean;
}

/** Cómo se nombra cada estado en pantalla. Sus colores están en globals.css. */
export const ESTADO_NOMBRE: Record<EstadoVisual, string> = {
  PENDIENTE:  'Pendiente',
  DISPONIBLE: 'Podés cursarla',
  CURSANDO:   'Cursando',
  REGULAR:    'Regular',
  APROBADA:   'Aprobada',
};
