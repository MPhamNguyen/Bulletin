begin;

-- Hosted trigger previously replaced INSERT timestamps and reverted every UPDATE.
drop trigger if exists set_listing_created_at on public.listings;

-- Time is assigned by the posting operation, not by a column default.
-- Explicit administrative inserts/updates can supply their own created_at.
alter table public.listings alter column created_at drop default;

create or replace function public.post_listing(p_listing jsonb)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    listing public.listings;
begin
    -- Match the hosted INSERT policies; definer rights are required because
    -- authenticated clients cannot write the protected created_at column.
    if auth.uid() is null or private.bulletin_account_is_active(auth.uid()) is not true then
        raise exception 'An active account is required' using errcode = '42501';
    end if;
    listing := jsonb_populate_record(null::public.listings, p_listing);
    if auth.uid() is null or listing.user_id is distinct from auth.uid() then
        raise exception 'Only the authenticated seller can post a listing'
            using errcode = '42501';
    end if;

    -- Ownership/account checks above mirror INSERT RLS. Constraints and triggers still apply.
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
