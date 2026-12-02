create or replace function public.eliminar_mi_cuenta()
returns void
language plpgsql
security definer
set search_path = ''
as $fn$
declare
    usuario uuid := auth.uid();
    negocio_ids integer[];
    pedido_record record;
    item_record record;
begin
    if usuario is null then
        raise exception 'Debes iniciar sesion para eliminar tu cuenta';
    end if;

    select coalesce(array_agg(id), '{}')
    into negocio_ids
    from public.negocios
    where propietario_id = usuario;

    if exists (
        select 1
        from public.pedidos
        where (cliente_id = usuario or negocio_id = any(negocio_ids))
          and estado in ('PREPARANDO', 'LISTO')
    ) then
        raise exception 'Finaliza o entrega tus pedidos en curso antes de eliminar tu cuenta';
    end if;

    for pedido_record in
        select id, oferta_id
        from public.pedidos
        where cliente_id = usuario
          and estado = 'RESERVADO'
    loop
        if exists (select 1 from public.pedido_items where pedido_id = pedido_record.id) then
            for item_record in
                select oferta_id, cantidad
                from public.pedido_items
                where pedido_id = pedido_record.id
            loop
                update public.ofertas
                set cantidad_disponible = cantidad_disponible + item_record.cantidad
                where id = item_record.oferta_id;
            end loop;
        else
            update public.ofertas
            set cantidad_disponible = cantidad_disponible + 1
            where id = pedido_record.oferta_id;
        end if;
    end loop;

    delete from public.notificaciones
    where destinatario_id = usuario
       or pedido_id in (
           select id from public.pedidos
           where cliente_id = usuario or negocio_id = any(negocio_ids)
       )
       or oferta_id in (
           select id from public.ofertas where negocio_id = any(negocio_ids)
       );

    delete from public.pedido_items
    where pedido_id in (
        select id from public.pedidos
        where cliente_id = usuario or negocio_id = any(negocio_ids)
    )
       or oferta_id in (
           select id from public.ofertas where negocio_id = any(negocio_ids)
       );

    delete from public.pedidos
    where cliente_id = usuario
       or negocio_id = any(negocio_ids);

    delete from public.ofertas
    where negocio_id = any(negocio_ids);

    delete from public.negocios
    where propietario_id = usuario;

    delete from public.perfiles
    where id = usuario;

    delete from auth.users
    where id = usuario;
end;
$fn$;

revoke all on function public.eliminar_mi_cuenta() from public, anon;
grant execute on function public.eliminar_mi_cuenta() to authenticated;
