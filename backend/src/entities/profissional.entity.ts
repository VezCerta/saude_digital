import { Entity, PrimaryGeneratedColumn, Column } from 'typeorm';

@Entity('profissionais')
export class Profissional {
  @PrimaryGeneratedColumn()
  id: number;

  @Column({ length: 150 })
  nome: string;

  @Column({ length: 80 })
  cargo: string;

  @Column({
    name: 'registro_profissional',
    type: 'varchar',
    length: 50,
    nullable: true,
  })
  registroProfissional: string | null;

  @Column({ name: 'fila_pausada', type: 'boolean', default: false })
  filaPausada: boolean;

  @Column({ type: 'varchar', length: 30, nullable: true })
  consultorio: string | null;

  @Column({ name: 'tempo_medio_minutos', type: 'integer', default: 15 })
  tempoMedioMinutos: number;
}
