package br.ufscar.dc.dsw.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "interesse", uniqueConstraints = @UniqueConstraint(
        name = "uk_interesse_ativo", columnNames = {"gato_id", "usuario_ativo"}))
public class Interesse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gato_id", nullable = false)
    private Gato gato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "encerrado_em")
    private LocalDateTime encerradoEm;

    @Column(name = "usuario_ativo", insertable = false, updatable = false,
            columnDefinition = "BIGINT GENERATED ALWAYS AS (IF(encerrado_em IS NULL, usuario_id, NULL)) STORED")
    private Long usuarioAtivo;

    protected Interesse() {}

    public Interesse(Gato gato, Usuario usuario) {
        this.gato = gato;
        this.usuario = usuario;
        this.criadoEm = LocalDateTime.now(ZoneOffset.UTC);
    }
}
