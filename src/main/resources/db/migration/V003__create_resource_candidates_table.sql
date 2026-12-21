create sequence resource_candidate_id_seq start with 100 increment by 50;

create table resource_candidates
(
    id             bigint    not null default nextval('resource_candidate_id_seq'),
    raw_message_id bigint    not null references raw_messages (id),
    url            text      not null,
    resource_type  text      not null,
    notes          text,
    status         text      not null default 'NEW',
    created_at     timestamp not null default CURRENT_TIMESTAMP,
    updated_at     timestamp,
    version        bigint    not null default 0,
    primary key (id),
    constraint resource_candidates_url_unique unique (url)
);
