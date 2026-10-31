create extension if not exists pg_trgm;


create function f_unaccent(text) returns text
    language sql immutable parallel safe strict as
$$ select public.unaccent('public.unaccent'::regdictionary, $1) $$;

create index evento_busca_trgm_idx
    on evento
    using gin (f_unaccent(coalesce(nome, '') || ' ' || coalesce(descricao, '')) gin_trgm_ops);
