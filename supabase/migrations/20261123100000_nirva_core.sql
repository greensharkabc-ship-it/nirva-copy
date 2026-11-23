-- Nirva core tables. Every phone signs in anonymously; auth.uid() is the phone.
-- Stored: settings, what the user asked, and the steps Nirva gave. Never voice audio, never screen contents.

-- One row per phone.
create table public.devices (
  id uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  created_at timestamptz not null default now(),
  last_seen timestamptz not null default now(),
  phone_model text,
  android_version text,
  app_version text,
  lang text,
  text_size real,
  speech_speed text,
  dot_size int
);

-- One row per step Nirva planned, written by the help function as the phone's own user.
create table public.help_steps (
  id bigint generated always as identity primary key,
  device_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  session_id uuid not null,
  created_at timestamptz not null default now(),
  app_package text,
  lang text,
  transcript text,
  step_type text not null,
  step_no int,
  total int,
  say text,
  target_label text,
  ms int
);
create index help_steps_device_time on public.help_steps (device_id, created_at desc);
create index help_steps_session on public.help_steps (session_id);

-- Daily call counts per phone, so one phone (or a bug) can't burn the speech and AI credits.
create table public.usage_daily (
  device_id uuid not null references auth.users (id) on delete cascade,
  day date not null,
  plan int not null default 0,
  stt int not null default 0,
  tts int not null default 0,
  primary key (device_id, day)
);

alter table public.devices enable row level security;
alter table public.help_steps enable row level security;
alter table public.usage_daily enable row level security;

-- A phone sees and writes only its own rows.
create policy "own device: read" on public.devices for select to authenticated using (id = (select auth.uid()));
create policy "own device: add" on public.devices for insert to authenticated with check (id = (select auth.uid()));
create policy "own device: change" on public.devices for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy "own steps: read" on public.help_steps for select to authenticated using (device_id = (select auth.uid()));
create policy "own steps: add" on public.help_steps for insert to authenticated with check (device_id = (select auth.uid()));

-- usage_daily is read-only to the phone; only bump_usage() changes it.
create policy "own usage: read" on public.usage_daily for select to authenticated using (device_id = (select auth.uid()));

revoke all on public.devices, public.help_steps, public.usage_daily from anon;
grant select, insert, update on public.devices to authenticated;
grant select, insert on public.help_steps to authenticated;
grant select on public.usage_daily to authenticated;

-- Count one call of `kind` for the signed-in phone today (India time) and return today's total.
create function public.bump_usage(kind text)
returns int
language plpgsql
security definer
set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  today date := (now() at time zone 'Asia/Kolkata')::date;
  n int;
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
  return n;
end;
$$;

revoke execute on function public.bump_usage(text) from public, anon;
grant execute on function public.bump_usage(text) to authenticated;
