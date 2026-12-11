create sequence raw_message_id_seq start with 100 increment by 50;

create table raw_messages
(
    id              bigint    not null default nextval('raw_message_id_seq'),
    source_id       text      not null,
    source_type     text      not null,
    external_id     text      not null,
    raw_payload     jsonb     not null,
    content_payload jsonb     not null,
    discovered_at   timestamp not null,
    published_at    timestamp,
    created_at      timestamp not null default CURRENT_TIMESTAMP,
    updated_at      timestamp,
    version         bigint    not null default 0,
    primary key (id),
    constraint raw_messages_source_external_id_unique unique (source_type, external_id)
);
