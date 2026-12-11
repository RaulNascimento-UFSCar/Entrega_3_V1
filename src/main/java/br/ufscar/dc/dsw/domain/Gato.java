package br.ufscar.dc.dsw.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@DynamicUpdate
@Check(name = "chk_gato_contato", constraints = "contato IS NULL OR REGEXP_LIKE(contato, '[^[:space:]]')")
@Check(name = "chk_gato_consentimento",
        constraints = "autoriza_contato = FALSE OR (autoriza_contato = TRUE AND contato IS NOT NULL)")
@Check(name = "chk_gato_publicacao",
        constraints = "disponibilidade <> 'DISPONIVEL' OR autoriza_contato = TRUE")
@Table(
        name = "gato",
        indexes = {
                @Index(name = "idx_gato_catalogo", columnList = "disponibilidade,data_cadastro,id"),
                @Index(name = "idx_gato_usuario", columnList = "usuario_id,id")
        }
)
public class Gato {

    public static final int LIMITE_CONTATO = 254;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "usuario_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_gato_usuario")
    )
    private Usuario usuario;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "disponibilidade",
            nullable = false,
            length = 20,
            columnDefinition = "varchar(20) collate utf8mb4_0900_bin"
    )
    private DisponibilidadeGato disponibilidade = DisponibilidadeGato.INDISPONIVEL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) collate utf8mb4_0900_bin")
    private EspecieAnimal especie = EspecieAnimal.GATO;

    @Column(length = LIMITE_CONTATO)
    private String contato;

    @Column(name = "autoriza_contato", nullable = false)
    private boolean autorizaContato;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "faixa_etaria",
            length = 20,
            columnDefinition = "varchar(20) collate utf8mb4_0900_bin"
    )
    private FaixaEtaria faixaEtaria;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "sexo",
            length = 20,
            columnDefinition = "varchar(20) collate utf8mb4_0900_bin"
    )
    private SexoGato sexo;

    // O DATETIME guarda a data UTC definida pelo serviço, sem conversão de fuso na leitura.
    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(name = "data_cadastro", nullable = false, columnDefinition = "datetime(6)")
    private LocalDateTime dataCadastro;

    protected Gato() {
        // Construtor exigido pelo JPA.
    }

    public Gato(String nome, String descricao, Usuario usuario) {
        this.nome = nome;
        this.descricao = descricao;
        this.usuario = usuario;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public DisponibilidadeGato getDisponibilidade() {
        return disponibilidade;
    }

    public void setDisponibilidade(DisponibilidadeGato disponibilidade) {
        this.disponibilidade = disponibilidade;
    }

    public EspecieAnimal getEspecie() {
        return especie;
    }

    public void setEspecie(EspecieAnimal especie) {
        this.especie = especie;
    }

    public String getContato() {
        return contato;
    }

    public boolean isAutorizaContato() {
        return autorizaContato;
    }

    public void definirContato(String contato, boolean autorizaContato) {
        this.contato = contato;
        this.autorizaContato = autorizaContato;
    }

    public FaixaEtaria getFaixaEtaria() {
        return faixaEtaria;
    }

    public void setFaixaEtaria(FaixaEtaria faixaEtaria) {
        this.faixaEtaria = faixaEtaria;
    }

    public SexoGato getSexo() {
        return sexo;
    }

    public void setSexo(SexoGato sexo) {
        this.sexo = sexo;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDateTime dataCadastro) {
        this.dataCadastro = dataCadastro;
    }
}
