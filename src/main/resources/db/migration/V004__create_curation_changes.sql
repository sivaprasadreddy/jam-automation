alter table resource_candidates
    add column resource_content text,
    add column category text,
    add column relevant boolean,
    add column relevance_score integer check (relevance_score between 0 and 100),
    add column published_on date;

create index candidates_queue on resource_candidates (status, created_at, id);

create table resources (
    id bigint generated always as identity primary key,
    resource_candidate_id bigint not null unique references resource_candidates(id),
    url text not null,
    notes text,
    category text not null,
    status text not null default 'PENDING' check (status in ('PENDING', 'PUBLISHED')),
    created_at timestamp not null default current_timestamp
);
