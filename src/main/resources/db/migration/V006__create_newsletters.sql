alter table jam_editions drop constraint jam_editions_status_check;
alter table jam_editions add constraint jam_editions_status_check check (status in ('DRAFT', 'PUBLISHED'));

-- The Markdown text of an edition: a draft until the edition is published.
create table newsletters (
    edition_id bigint primary key references jam_editions(id),
    content text not null,
    version bigint not null default 1,
    created_at timestamp not null default current_timestamp,
    updated_at timestamp
);

-- The resources that the text was last generated from.
create table newsletter_resources (
    edition_id bigint not null references newsletters(edition_id),
    resource_id bigint not null references resources(id),
    primary key (edition_id, resource_id)
);
