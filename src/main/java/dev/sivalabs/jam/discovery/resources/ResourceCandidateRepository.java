package dev.sivalabs.jam.discovery.resources;

import org.springframework.data.jpa.repository.JpaRepository;

interface ResourceCandidateRepository extends JpaRepository<ResourceCandidateEntity, Long> {
    boolean existsByUrl(String url);
}
