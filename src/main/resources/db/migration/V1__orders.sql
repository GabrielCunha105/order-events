create table orders (
    id uuid primary key,
    customer_id uuid not null,
    total_cents bigint not null check ( total_cents > 0 ),
    status varchar(20) not null check (status in ('PENDING','PROCESSED')),
    items jsonb not null,
    created_at timestamptz not null default now()
);
