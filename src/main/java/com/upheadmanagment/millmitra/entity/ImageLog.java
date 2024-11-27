package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;


@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(name = "image_log", indexes = @Index(name = "idx_image_log", columnList = "modify_name, dir"))
public class ImageLog{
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
