package dev.sivalabs.jam.discovery.resources;

import dev.sivalabs.jam.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

@Entity
@Table(name = "resource_candidates")
class ResourceCandidateEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "resource_candidate_id_generator")
    @SequenceGenerator(name = "resource_candidate_id_generator", sequenceName = "resource_candidate_id_seq")
    private Long id;

    @Column(name = "raw_message_id", nullable = false)
    private Long rawMessageId;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "resource_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private ResourceType resourceType;

    @Column(name = "notes")
    private String notes;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ResourceStatus status;

    public Long getId() {
        return id;
    }

    public Long getRawMessageId() {
        return rawMessageId;
    }

    public void setRawMessageId(Long rawMessageId) {
        this.rawMessageId = rawMessageId;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public void setResourceType(ResourceType resourceType) {
        this.resourceType = resourceType;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }
}
