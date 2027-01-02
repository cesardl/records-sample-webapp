package org.kodejava.example.mybatis.domain;

import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * @author Cesardl
 */
public class Record implements Serializable {

    private static final long serialVersionUID = 4697710587956239579L;
    private Integer id;
    private String title;
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate releaseDate;
    private Integer artistId;
    private Integer labelId;
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate created;
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate modified;

    public Record() {
        LocalDate today = LocalDate.now(ZoneId.systemDefault()); // the image sets TZ=America/Lima
        releaseDate = today;
        created = today;
        modified = today;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public Integer getArtistId() {
        return artistId;
    }

    public void setArtistId(Integer artistId) {
        this.artistId = artistId;
    }

    public Integer getLabelId() {
        return labelId;
    }

    public void setLabelId(Integer labelId) {
        this.labelId = labelId;
    }

    public LocalDate getCreated() {
        return created;
    }

    public void setCreated(LocalDate created) {
        this.created = created;
    }

    public LocalDate getModified() {
        return modified;
    }

    public void setModified(LocalDate modified) {
        this.modified = modified;
    }

    @Override
    public String toString() {
        return "Record{"
                + "id=" + id
                + ", title='" + title + "'"
                + ", releaseDate=" + releaseDate
                + ", artistId=" + artistId
                + ", labelId=" + labelId
                + "}";
    }
}
