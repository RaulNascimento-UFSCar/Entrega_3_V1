package br.ufscar.dc.dsw.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "foto_anuncio")
public class FotoAnuncio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "gato_id", nullable = false, unique = true)
    private Gato gato;

    @Lob
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] conteudo;

    protected FotoAnuncio() {}

    public FotoAnuncio(Gato gato) {
        this.gato = gato;
    }

    public void substituir(byte[] conteudo) {
        this.conteudo = conteudo;
    }
}
