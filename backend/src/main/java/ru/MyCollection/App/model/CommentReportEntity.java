package ru.MyCollection.App.model;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import jakarta.validation.constraints.NotBlank;
import ru.MyCollection.App.model.entityEnums.ReportStatus;

@Entity
@Table(name = "comment_report")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentReportEntity {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "comment_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_comment_report_comment",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    private CommentEntity comment;

    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Column(name = "message", columnDefinition = "text", nullable = false)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @ColumnDefault("'PENDING'")
    private ReportStatus status = ReportStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "checker_moderator_id",
            nullable = true,
            foreignKey = @ForeignKey(
                    name = "fk_comment_report_checkerModerator",
                    options = ForeignKeyOptions.CASCADE_UPDATE_RESTRICT_DELETE
            )
    )
    @JsonIgnoreProperties({
            "email",
            "passwordHash",
            "roles",
            "emailVerifiedAt",
            "createdAt",
            "updateAt",
            "lastLoginAt",
            "isDeleted"
    })
    private UserEntity checkerModerator;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;

    // Nullable only for historical reports whose author was not recorded.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", updatable = false)
    @JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    private UserEntity author;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "checked_at")
    private OffsetDateTime checkedAt;
}

