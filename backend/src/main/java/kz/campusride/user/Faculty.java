package kz.campusride.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * University faculty. Used by the "same faculty" ride matching strategy.
 */
@Entity
@Table(name = "faculties")
public class Faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(name = "name_kk", nullable = false, length = 150)
    private String nameKk;

    @Column(name = "name_ru", nullable = false, length = 150)
    private String nameRu;

    protected Faculty() {
        // required by JPA
    }

    public Faculty(String code, String nameKk, String nameRu) {
        this.code = code;
        this.nameKk = nameKk;
        this.nameRu = nameRu;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getNameKk() {
        return nameKk;
    }

    public String getNameRu() {
        return nameRu;
    }
}
