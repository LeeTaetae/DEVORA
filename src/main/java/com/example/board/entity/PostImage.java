package com.example.board.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.util.Date;

@Entity
@Table(name = "postImages")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class PostImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_image_id")
    private Long id;

    @Column(name = "post_image_original_name")
    private String original_name;

    @Column(name = "post_image_stored_name")
    private String stored_name;

    @Column(name = "post_image_file_path")
    private String file_path;

    @Column(name = "post_image_file_size")
    private String file_size;

    @Column(name = "post_image_content_type")
    private String content_type;

    @CreationTimestamp
    @Column(name = "post_image_create_at")
    private Date created_at;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_post_id")
    private Post post;

}
