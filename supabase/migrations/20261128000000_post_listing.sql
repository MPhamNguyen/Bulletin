begin;

-- Time is assigned by the posting operation, not by a column default.
-- Explicit administrative inserts/updates can supply their own created_at.
alter table public.listings alter column created_at drop default;

create or replace function public.post_listing(p_listing jsonb)
returns void
language plpgsql
security invoker
set search_path = ''
as $$
declare
    listing public.listings;
begin
    listing := jsonb_populate_record(null::public.listings, p_listing);
    if auth.uid() is null or listing.user_id is distinct from auth.uid() then
        raise exception 'Only the authenticated seller can post a listing'
            using errcode = '42501';
    end if;

    -- Keep the caller's RLS checks and database constraints in force.
    -- Ignore any timestamp supplied in the RPC payload.
    insert into public.listings (
        id, name, user_id, category, condition, price, description,
        status, buyer_id, attributes, created_at
    ) values (
        listing.id, listing.name, listing.user_id, listing.category,
        listing.condition, listing.price, listing.description,
        listing.status, listing.buyer_id, listing.attributes, now()
    );
end;
$$;

revoke all on function public.post_listing(jsonb) from public, anon;
grant execute on function public.post_listing(jsonb) to authenticated;

commit;
