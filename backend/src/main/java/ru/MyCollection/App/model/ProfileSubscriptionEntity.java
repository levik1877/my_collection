package ru.MyCollection.App.model;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import java.time.OffsetDateTime;

@Entity
@Table(name = "profile_subscription", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "profile_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileSubscriptionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ProfileEntity profile;
    @Column(name = "subscribe_at", nullable = false)
    private OffsetDateTime subscribeAt;
    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;
}
