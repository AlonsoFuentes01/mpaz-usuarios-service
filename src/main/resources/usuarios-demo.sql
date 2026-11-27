INSERT INTO usuario (nombre, correo, rol)
SELECT 'Usuario Demo', 'mantencion@example.com', 'MANTENCION'
WHERE NOT EXISTS (
    SELECT 1 FROM usuario WHERE correo = 'mantencion@example.com'
);
