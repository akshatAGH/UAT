package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.GenericGenerator;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(name = "image_log", indexes = @Index(name = "idx_image_log", columnList = "modify_name, dir"))
public class ImageLog extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "image_name")
    private String imageName;
    @Column(name = "modify_name")
    private String modifyName;
    @Column(name = "dir")
    private String directory;

}
