package cl.mpaz.mpaz_usuarios_service;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(name = "cuentas_reservas")
class CuentaReserva {
    @Id
    String usuario;
    String hashClave;

    protected CuentaReserva() {}

    CuentaReserva(String usuario, String hashClave) {
        this.usuario = usuario;
        this.hashClave = hashClave;
    }
}

interface CuentaReservaRepository extends JpaRepository<CuentaReserva, String> {
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "insert into cuentas_reservas (usuario, hash_clave) values (?1, ?2)", nativeQuery = true)
    void insertar(String usuario, String hashClave);
}
