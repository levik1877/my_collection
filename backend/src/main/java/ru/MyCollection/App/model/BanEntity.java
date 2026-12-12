package ru.MyCollection.App.model;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import ru.MyCollection.App.model.entityEnums.BanStatus;
import org.hibernate.annotations.ColumnDefault;
import java.time.OffsetDateTime;

@Entity
@Table(name = "ban")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BanEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"passwordHash", "email", "roles", "emailVerifiedAt", "lastLoginAt"})
    private UserEntity user;

    @Column(name = "message", nullable = false, length = 4000)
    private String message;

    @Column(name = "time")
    private OffsetDateTime time;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "moderator_id", nullable = false)
    @JsonIgnoreProperties({"passwordHash", "email", "roles", "emailVerifiedAt", "lastLoginAt"})
    private UserEntity moderator;

    @Column(name = "banned_at", nullable = false, updatable = false)
    private OffsetDateTime bannedAt;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @ColumnDefault("'BANNED'")
    private BanStatus status = BanStatus.BANNED;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_report_id")
    private PostReportEntity postReport;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_report_id")
    private CommentReportEntity commentReport;
}
