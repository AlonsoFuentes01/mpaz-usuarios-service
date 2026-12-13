package cl.mpaz.mpaz_usuarios_service;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name = "cuentas_reservas")
class CuentaReserva {
    @Id
    String usuario;

    String hashClave;

    @Column(length = 80)
    String nombre;

    @Column(columnDefinition = "TEXT")
    String fotoPerfil;

    protected CuentaReserva() {}

    CuentaReserva(String usuario, String hashClave, String nombre) {
        this.usuario = usuario;
        this.hashClave = hashClave;
        this.nombre = nombre;
    }
}

interface CuentaReservaRepository extends JpaRepository<CuentaReserva, String> {
    @Transactional
    @Modifying
    @Query(
            value = "insert into cuentas_reservas (usuario, hash_clave, nombre) values (?1, ?2, ?3)",
            nativeQuery = true
    )
    void insertar(String usuario, String hashClave, String nombre);
}