package ru.MyCollection.App.model;

import ru.MyCollection.App.model.entityEnums.CommunityType;

import java.util.ArrayList;
import java.util.Collection;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "community")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommunityEntity {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    @ColumnDefault("'COMMUNITY'")
    private CommunityType type = CommunityType.COMMUNITY;

    @Column(name = "owner_id")
    private Long ownerId;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "communities_tags", joinColumns = @JoinColumn(name = "community_id"), inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Collection<TagEntity> tags;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avatar_file_id")
    private UploadedFileEntity avatarFile;
    public CommunityEntity(Long id, String name, String description, Boolean isDeleted, CommunityType type, Long ownerId) {
        this(id, name, description, isDeleted, type, ownerId, new ArrayList<>(), null);
    }
}

