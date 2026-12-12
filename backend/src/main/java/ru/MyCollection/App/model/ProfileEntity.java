package ru.MyCollection.App.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;

@Entity
@Table(name = "profile")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileEntity {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_profile_user",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private UserEntity owner;

    @Column(name = "public_name", length = 255, nullable = false)
    private String publicName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "avatar_file_id",
            foreignKey = @ForeignKey(
                    name = "fk_profile_avatar_file",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private UploadedFileEntity avatarFile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "cover_file_id",
            foreignKey = @ForeignKey(
                    name = "fk_profile_cover_file",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private UploadedFileEntity coverFile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "location_id",
            foreignKey = @ForeignKey(
                    name = "fk_profile_location",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private LocationEntity location;

    @Column(name = "reputation", nullable = false)
    @ColumnDefault("0")
    private Integer reputation = 0;

    @Column(name = "description", length = 4000)
    private String description;

    @Column(name = "update_at")
    private LocalDate updateAt;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "community_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_profile_community",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private CommunityEntity community;

    // Updated atomically through ProfileRepository, never by ordinary profile edits.
    @Column(name = "subscriber_count", nullable = false, updatable = false)
    @ColumnDefault("0")
    private Long subscriberCount = 0L;

    public ProfileEntity(Long id, UserEntity owner, String publicName, UploadedFileEntity avatarFile,
            UploadedFileEntity coverFile, LocationEntity location, Integer reputation, String description,
            LocalDate updateAt, Boolean isDeleted, CommunityEntity community) {
        this(id, owner, publicName, avatarFile, coverFile, location, reputation, description,
                updateAt, isDeleted, community, 0L);
    }
}
