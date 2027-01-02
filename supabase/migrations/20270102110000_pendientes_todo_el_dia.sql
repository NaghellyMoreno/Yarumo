-- T-18 · Pendientes sin hora (ADR 0011). De fecha_hora solo cuenta el día.
-- Las políticas de pendientes no cambian: son por fila.
alter table public.pendientes
  add column todo_el_dia boolean not null default false,
  add constraint pendientes_todo_el_dia_con_fecha check (not todo_el_dia or fecha_hora is not null);
