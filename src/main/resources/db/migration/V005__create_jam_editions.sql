create table jam_editions (
    id bigint generated always as identity primary key,
    edition_month date not null unique check (extract(day from edition_month) = 1),
    status text not null default 'DRAFT' check (status in ('DRAFT')),
    created_at timestamp not null default current_timestamp
);

-- A resource belongs to at most one edition; null means it is still available.
alter table resources add column edition_id bigint references jam_editions(id);

create index resources_edition on resources (edition_id);
