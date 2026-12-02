-- Public release: store only daily call counts, keep them 30 days, and cap total spending per day.
-- Privacy policy: nothing the user said or saw is stored; the phone's anonymous id and daily counts only.

-- 1. No more conversation logs or device details.
delete from public.help_steps;
revoke insert on public.help_steps from authenticated;
delete from public.devices;
revoke insert, update on public.devices from authenticated;

-- 2. Whole-app daily totals: one bug or abuser can't burn every credit (the app says "try later" when hit).
create table public.usage_global (
  day date primary key,
  plan int not null default 0,
  stt int not null default 0,
  tts int not null default 0
);
alter table public.usage_global enable row level security; -- no policies: only bump_usage() touches it
revoke all on public.usage_global from anon, authenticated;

-- Caps for the whole app per day (India time). Raise them as real users grow.
create or replace function public.global_cap(kind text)
returns int
language sql
immutable
set search_path = ''
as $$ select case kind when 'plan' then 3000 when 'stt' then 1500 else 6000 end $$;

-- Same contract as before (returns this phone's count today), but returns a huge number when the whole app is over its cap.
create or replace function public.bump_usage(kind text)
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  today date := (now() at time zone 'Asia/Kolkata')::date;
  n int;
  g int;
begin
  if uid is null then
    raise exception 'not signed in';
  end if;
  if kind not in ('plan', 'stt', 'tts') then
    raise exception 'unknown kind %', kind;
  end if;
  insert into public.usage_daily as u (device_id, day, plan, stt, tts)
  values (uid, today, (kind = 'plan')::int, (kind = 'stt')::int, (kind = 'tts')::int)
  on conflict (device_id, day) do update
    set plan = u.plan + (kind = 'plan')::int,
        stt = u.stt + (kind = 'stt')::int,
        tts = u.tts + (kind = 'tts')::int
  returning case kind when 'plan' then u.plan when 'stt' then u.stt else u.tts end into n;

  insert into public.usage_global as u (day, plan, stt, tts)
  values (today, (kind = 'plan')::int, (kind = 'stt')::int, (kind = 'tts')::int)
  on conflict (day) do update
    set plan = u.plan + (kind = 'plan')::int,
        stt = u.stt + (kind = 'stt')::int,
        tts = u.tts + (kind = 'tts')::int
  returning case kind when 'plan' then u.plan when 'stt' then u.stt else u.tts end into g;

  if g > public.global_cap(kind) then
    return 2147483647;
  end if;
  return n;
end;
$$;
revoke execute on function public.bump_usage(text) from public, anon;
grant execute on function public.bump_usage(text) to authenticated;
revoke execute on function public.global_cap(text) from public, anon, authenticated;

-- 3. Keep counts 30 days, then delete them (daily, 03:15 India time). Also remove anonymous accounts unused for 90 days.
create extension if not exists pg_cron;
select cron.schedule('nirva-retention', '45 21 * * *', $job$
  delete from public.usage_daily where day < (now() at time zone 'Asia/Kolkata')::date - 30;
  delete from public.usage_global where day < (now() at time zone 'Asia/Kolkata')::date - 30;
  delete from auth.users where is_anonymous and coalesce(last_sign_in_at, created_at) < now() - interval '90 days';
$job$);
