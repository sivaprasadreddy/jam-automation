package dev.sivalabs.jam.discovery.resources;

import org.springframework.data.jpa.repository.JpaRepository;

interface RawMessageRepository extends JpaRepository<RawMessageEntity, Long> {}
