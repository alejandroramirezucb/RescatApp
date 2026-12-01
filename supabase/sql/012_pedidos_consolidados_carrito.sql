begin;

create table if not exists public.pedido_items (
    id integer generated always as identity primary key,
    pedido_id integer not null references public.pedidos(id) on delete cascade,
    oferta_id integer not null references public.ofertas(id) on delete restrict,
    nombre_oferta text not null,
    cantidad integer not null check (cantidad > 0),
    precio_unitario numeric(12,2) not null check (precio_unitario > 0),
    ahorro_unitario numeric(12,2) not null check (ahorro_unitario >= 0),
    peso_kg_unitario numeric(10,3) not null check (peso_kg_unitario > 0)
);
create index if not exists pedido_items_pedido_idx on public.pedido_items(pedido_id);

alter table public.pedido_items enable row level security;
revoke all on public.pedido_items from public, anon, authenticated;
grant select on public.pedido_items to authenticated;
drop policy if exists pedido_items_participantes on public.pedido_items;
create policy pedido_items_participantes on public.pedido_items for select to authenticated
using (
    exists(
        select 1 from public.pedidos p
        where p.id = pedido_id
          and (
              p.cliente_id = (select auth.uid())
              or exists(
                  select 1 from public.negocios n
                  where n.id = p.negocio_id and n.propietario_id = (select auth.uid())
              )
          )
    )
);

create or replace function public.reservar_carrito(p_items jsonb, p_solicitud_id uuid)
returns setof public.pedidos language plpgsql security definer set search_path = '' as $$
declare
    usuario uuid := auth.uid();
    nombre_cliente text;
    solicitud record;
    oferta public.ofertas%rowtype;
    primera_oferta public.ofertas%rowtype;
    negocio public.negocios%rowtype;
    pedido public.pedidos%rowtype;
    v_negocio_id integer := null;
    v_total_pagado numeric(12,2) := 0;
    v_total_ahorro numeric(12,2) := 0;
    v_total_peso numeric(10,3) := 0;
    v_resumen text := '';
    v_items_procesados integer := 0;
begin
    if usuario is null or p_solicitud_id is null then
        raise exception 'Se necesita sesion y solicitud_id';
    end if;
    if p_items is null or jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) = 0 then
        raise exception 'El carrito esta vacio';
    end if;
    select nombre into nombre_cliente from public.perfiles where id = usuario and rol = 'CLIENTE';
    if not found then raise exception 'Solo un cliente puede reservar'; end if;

    perform pg_catalog.pg_advisory_xact_lock(
        pg_catalog.hashtextextended(usuario::text || ':' || p_solicitud_id::text, 0)
    );
    select * into pedido from public.pedidos
    where cliente_id = usuario and solicitud_id = p_solicitud_id;
    if found then
        return next pedido;
        return;
    end if;

    for solicitud in
        select (item->>'oferta_id')::integer as oferta_id,
               sum((item->>'cantidad')::integer)::integer as cantidad
        from jsonb_array_elements(p_items) as item
        group by (item->>'oferta_id')::integer
        order by (item->>'oferta_id')::integer
    loop
        if solicitud.oferta_id is null or solicitud.cantidad is null or solicitud.cantidad <= 0 then
            raise exception 'Cantidad invalida en el carrito';
        end if;
        select * into oferta from public.ofertas where id = solicitud.oferta_id for update;
        if not found then raise exception 'Oferta no encontrada'; end if;

        if v_negocio_id is null then
            v_negocio_id := oferta.negocio_id;
            primera_oferta := oferta;
            select * into negocio from public.negocios where id = v_negocio_id;
        elsif oferta.negocio_id <> v_negocio_id then
            raise exception 'Todos los productos del carrito deben pertenecer al mismo negocio';
        end if;

        if not negocio.activo or oferta.estado <> 'ACTIVA' or oferta.cantidad_disponible < solicitud.cantidad then
            raise exception 'No hay stock suficiente para %', oferta.nombre;
        end if;
        if ((oferta.fecha_retiro + oferta.hora_retiro_hasta) at time zone 'America/La_Paz') <= now() then
            raise exception 'El horario de retiro de % ya vencio', oferta.nombre;
        end if;

        update public.ofertas
        set cantidad_disponible = cantidad_disponible - solicitud.cantidad
        where id = oferta.id;

        v_total_pagado := v_total_pagado + (oferta.precio_rescate * solicitud.cantidad);
        v_total_ahorro := v_total_ahorro + ((oferta.precio_normal - oferta.precio_rescate) * solicitud.cantidad);
        v_total_peso := v_total_peso + (oferta.peso_kg * solicitud.cantidad);
        v_resumen := case
            when v_resumen = '' then solicitud.cantidad::text || 'x ' || oferta.nombre
            else v_resumen || ', ' || solicitud.cantidad::text || 'x ' || oferta.nombre
        end;
        v_items_procesados := v_items_procesados + 1;
    end loop;

    if v_items_procesados = 0 then
        raise exception 'El carrito esta vacio';
    end if;

    insert into public.pedidos(
        cliente_id, cliente_nombre, negocio_id, oferta_id, solicitud_id, nombre_oferta, comercio,
        categoria, precio_pagado, ahorro, peso_kg, fecha_retiro, hora_retiro_desde, hora_retiro_hasta, imagen_url
    )
    values (
        usuario, nombre_cliente, negocio.id, primera_oferta.id, p_solicitud_id, v_resumen, negocio.nombre,
        primera_oferta.categoria, v_total_pagado, v_total_ahorro, v_total_peso,
        primera_oferta.fecha_retiro, primera_oferta.hora_retiro_desde, primera_oferta.hora_retiro_hasta,
        primera_oferta.imagen_url
    )
    returning * into pedido;

    for solicitud in
        select (item->>'oferta_id')::integer as oferta_id,
               sum((item->>'cantidad')::integer)::integer as cantidad
        from jsonb_array_elements(p_items) as item
        group by (item->>'oferta_id')::integer
        order by (item->>'oferta_id')::integer
    loop
        select * into oferta from public.ofertas where id = solicitud.oferta_id;
        insert into public.pedido_items(
            pedido_id, oferta_id, nombre_oferta, cantidad, precio_unitario, ahorro_unitario, peso_kg_unitario
        )
        values (
            pedido.id, oferta.id, oferta.nombre, solicitud.cantidad,
            oferta.precio_rescate, oferta.precio_normal - oferta.precio_rescate, oferta.peso_kg
        );
        if oferta.cantidad_disponible = 0 then
            insert into public.notificaciones(destinatario_id, rol_destino, titulo, mensaje, tipo, oferta_id)
            values (negocio.propietario_id, 'NEGOCIO', 'Oferta agotada', oferta.nombre, 'OFERTA_AGOTADA', oferta.id);
        end if;
    end loop;

    insert into public.notificaciones(destinatario_id, rol_destino, titulo, mensaje, tipo, pedido_id, oferta_id)
    values
        (usuario, 'CLIENTE', 'Reserva confirmada', v_resumen, 'PEDIDO_RESERVADO', pedido.id, primera_oferta.id),
        (negocio.propietario_id, 'NEGOCIO', 'Nuevo pedido', v_resumen, 'NUEVO_PEDIDO_VENDEDOR', pedido.id, primera_oferta.id);

    return next pedido;
end;
$$;

create or replace function public.cancelar_pedido(p_pedido_id integer)
returns setof public.pedidos language plpgsql security definer set search_path = '' as $$
declare
    usuario uuid := auth.uid();
    pedido public.pedidos%rowtype;
    propietario uuid;
    item record;
    tiene_items boolean := false;
begin
    if usuario is null then raise exception 'Se necesita sesion'; end if;
    select * into pedido from public.pedidos where id = p_pedido_id for update;
    if not found then raise exception 'Pedido no encontrado'; end if;
    select propietario_id into propietario from public.negocios where id = pedido.negocio_id;
    if usuario <> pedido.cliente_id and usuario <> propietario then
        raise exception 'No tienes acceso a este pedido';
    end if;
    if pedido.estado = 'CANCELADO' then return next pedido; return; end if;
    if pedido.estado <> 'RESERVADO' then
        raise exception 'Solo se cancela un pedido reservado';
    end if;

    for item in
        select oferta_id, cantidad from public.pedido_items where pedido_id = pedido.id
    loop
        tiene_items := true;
        update public.ofertas set cantidad_disponible = cantidad_disponible + item.cantidad
        where id = item.oferta_id;
    end loop;

    if not tiene_items then
        update public.ofertas set cantidad_disponible = cantidad_disponible + 1
        where id = pedido.oferta_id;
    end if;

    update public.pedidos set estado = 'CANCELADO', estado_pago_simulado = 'ANULADO'
    where id = pedido.id returning * into pedido;

    insert into public.notificaciones(destinatario_id, rol_destino, titulo, mensaje, tipo, pedido_id, oferta_id)
    values
        (pedido.cliente_id, 'CLIENTE', 'Pedido cancelado',
         pedido.nombre_oferta || '. Pago simulado anulado; no hubo un cobro bancario real.',
         'PEDIDO_CANCELADO', pedido.id, pedido.oferta_id),
        (propietario, 'NEGOCIO', 'Pedido cancelado',
         pedido.nombre_oferta || '. Stock devuelto y pago simulado anulado.',
         'PEDIDO_CANCELADO', pedido.id, pedido.oferta_id);
    return next pedido;
end;
$$;

revoke all on function public.reservar_carrito(jsonb, uuid) from public, anon, authenticated;
grant execute on function public.reservar_carrito(jsonb, uuid) to authenticated;
revoke all on function public.cancelar_pedido(integer) from public, anon, authenticated;
grant execute on function public.cancelar_pedido(integer) to authenticated;

notify pgrst, 'reload schema';
commit;
