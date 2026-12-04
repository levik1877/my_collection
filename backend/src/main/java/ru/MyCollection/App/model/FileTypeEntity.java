package ru.MyCollection.App.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import ru.MyCollection.App.model.entityEnums.FileCategory;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "file_type")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileTypeEntity {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "extension", length = 50, nullable = false, unique = true)
    private String extension;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 50, nullable = false)
    @ColumnDefault("'FILE'")
    private FileCategory category;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;
}