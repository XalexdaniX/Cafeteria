-- =====================================================================
-- Sistema de Gestión de Cafetería - Juan Valdez (Pardo 200)
-- Script de base de datos MySQL 8.x  (referencia para fase de build)
-- Destino final en el proyecto: src/main/resources/db/schema.sql
-- Base: juanvaldez
-- Requiere MySQL 8.0.16+ (para CHECK constraints aplicados)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS juanvaldez
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE juanvaldez;

-- ---------------------------------------------------------------------
-- Limpieza (orden inverso a las dependencias) para re-ejecución segura
-- ---------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS movimiento_inventario;
DROP TABLE IF EXISTS producto_insumo;
DROP TABLE IF EXISTS insumo;
DROP TABLE IF EXISTS proveedor;
DROP TABLE IF EXISTS comprobante_venta;
DROP TABLE IF EXISTS cobro;
DROP TABLE IF EXISTS detalle_pedido;
DROP TABLE IF EXISTS pedido;
DROP TABLE IF EXISTS caja_diaria;
DROP TABLE IF EXISTS medio_pago;
DROP TABLE IF EXISTS asignacion_turno;
DROP TABLE IF EXISTS turno;
DROP TABLE IF EXISTS empleado;
DROP TABLE IF EXISTS producto;
DROP TABLE IF EXISTS categoria;
SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 1. CATÁLOGO
-- =====================================================================
CREATE TABLE categoria (
    id_categoria BIGINT       NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(100) NOT NULL,
    PRIMARY KEY (id_categoria),
    UNIQUE KEY uq_categoria_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE producto (
    id_producto  BIGINT        NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(150)  NOT NULL,
    descripcion  VARCHAR(255)  NULL,
    precio       DECIMAL(10,2) NOT NULL,
    estado       VARCHAR(20)   NOT NULL DEFAULT 'ACTIVO',
    id_categoria BIGINT        NOT NULL,
    PRIMARY KEY (id_producto),
    KEY idx_producto_categoria (id_categoria),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria)
        REFERENCES categoria (id_categoria),
    CONSTRAINT chk_producto_precio CHECK (precio >= 0),
    CONSTRAINT chk_producto_estado CHECK (estado IN ('ACTIVO','INACTIVO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- 2. PERSONAL Y TURNOS
-- =====================================================================
CREATE TABLE empleado (
    id_empleado   BIGINT       NOT NULL AUTO_INCREMENT,
    nombres       VARCHAR(100) NOT NULL,
    apellidos     VARCHAR(100) NOT NULL,
    usuario       VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    cargo_base    VARCHAR(50)  NULL,
    estado        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_empleado),
    UNIQUE KEY uq_empleado_usuario (usuario),
    CONSTRAINT chk_empleado_estado CHECK (estado IN ('ACTIVO','INACTIVO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE turno (
    id_turno    BIGINT      NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(20) NOT NULL,
    hora_inicio TIME        NOT NULL,
    hora_fin    TIME        NOT NULL,
    PRIMARY KEY (id_turno),
    UNIQUE KEY uq_turno_nombre (nombre),
    CONSTRAINT chk_turno_nombre CHECK (nombre IN ('APERTURA','INTERMEDIO','CIERRE')),
    CONSTRAINT chk_turno_horario CHECK (hora_fin > hora_inicio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE asignacion_turno (
    id_asignacion   BIGINT      NOT NULL AUTO_INCREMENT,
    fecha           DATE        NOT NULL,
    puesto_asignado VARCHAR(20) NOT NULL,
    estado          VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADO',
    id_empleado     BIGINT      NOT NULL,
    id_turno        BIGINT      NOT NULL,
    PRIMARY KEY (id_asignacion),
    UNIQUE KEY uq_asignacion_emp_turno_fecha (id_empleado, id_turno, fecha),
    KEY idx_asignacion_empleado (id_empleado),
    KEY idx_asignacion_turno (id_turno),
    CONSTRAINT fk_asignacion_empleado FOREIGN KEY (id_empleado)
        REFERENCES empleado (id_empleado),
    CONSTRAINT fk_asignacion_turno FOREIGN KEY (id_turno)
        REFERENCES turno (id_turno),
    CONSTRAINT chk_asignacion_puesto CHECK (puesto_asignado IN ('CAJERO','BARISTA','ADMINISTRADOR')),
    CONSTRAINT chk_asignacion_estado CHECK (estado IN ('PROGRAMADO','CUMPLIDO','FALTA'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- 3. COBRO Y CAJA
-- =====================================================================
CREATE TABLE medio_pago (
    id_medio_pago      BIGINT      NOT NULL AUTO_INCREMENT,
    nombre             VARCHAR(30) NOT NULL,
    requiere_terminal  BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id_medio_pago),
    UNIQUE KEY uq_medio_pago_nombre (nombre),
    CONSTRAINT chk_medio_pago_nombre CHECK (nombre IN ('EFECTIVO','TARJETA_IZIPAY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE caja_diaria (
    id_caja                  BIGINT        NOT NULL AUTO_INCREMENT,
    fecha_apertura           DATETIME      NOT NULL,
    monto_inicial            DECIMAL(10,2) NOT NULL,
    fecha_cierre             DATETIME      NULL,
    monto_contado            DECIMAL(10,2) NULL,
    diferencia               DECIMAL(10,2) NULL,
    estado                   VARCHAR(20)   NOT NULL DEFAULT 'ABIERTA',
    id_empleado_responsable  BIGINT        NOT NULL,
    PRIMARY KEY (id_caja),
    KEY idx_caja_empleado (id_empleado_responsable),
    CONSTRAINT fk_caja_empleado FOREIGN KEY (id_empleado_responsable)
        REFERENCES empleado (id_empleado),
    CONSTRAINT chk_caja_estado CHECK (estado IN ('ABIERTA','CERRADA')),
    CONSTRAINT chk_caja_monto_inicial CHECK (monto_inicial >= 0),
    CONSTRAINT chk_caja_monto_contado CHECK (monto_contado IS NULL OR monto_contado >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- 4. PEDIDOS
-- =====================================================================
CREATE TABLE pedido (
    id_pedido            BIGINT        NOT NULL AUTO_INCREMENT,
    fecha_hora           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado               VARCHAR(30)   NOT NULL DEFAULT 'REGISTRADO',
    tipo_consumo         VARCHAR(20)   NOT NULL,
    total                DECIMAL(10,2) NOT NULL DEFAULT 0,
    id_empleado_registra BIGINT        NOT NULL,
    id_empleado_prepara  BIGINT        NULL,
    PRIMARY KEY (id_pedido),
    KEY idx_pedido_estado (estado),
    KEY idx_pedido_registra (id_empleado_registra),
    KEY idx_pedido_prepara (id_empleado_prepara),
    CONSTRAINT fk_pedido_registra FOREIGN KEY (id_empleado_registra)
        REFERENCES empleado (id_empleado),
    CONSTRAINT fk_pedido_prepara FOREIGN KEY (id_empleado_prepara)
        REFERENCES empleado (id_empleado),
    CONSTRAINT chk_pedido_estado CHECK (estado IN
        ('REGISTRADO','EN_PREPARACION','LISTO','ENTREGADO','PAGADO','CANCELADO')),
    CONSTRAINT chk_pedido_tipo CHECK (tipo_consumo IN ('EN_TIENDA','PARA_LLEVAR')),
    CONSTRAINT chk_pedido_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE detalle_pedido (
    id_detalle       BIGINT        NOT NULL AUTO_INCREMENT,
    cantidad         INT           NOT NULL,
    precio_unitario  DECIMAL(10,2) NOT NULL,
    subtotal         DECIMAL(10,2) NOT NULL,
    observacion      VARCHAR(255)  NULL,
    id_pedido        BIGINT        NOT NULL,
    id_producto      BIGINT        NOT NULL,
    PRIMARY KEY (id_detalle),
    KEY idx_detalle_pedido (id_pedido),
    KEY idx_detalle_producto (id_producto),
    CONSTRAINT fk_detalle_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto)
        REFERENCES producto (id_producto),
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_detalle_precio CHECK (precio_unitario >= 0),
    CONSTRAINT chk_detalle_subtotal CHECK (subtotal >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cobro (
    id_cobro              BIGINT        NOT NULL AUTO_INCREMENT,
    fecha_hora            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    monto                 DECIMAL(10,2) NOT NULL,
    vuelto                DECIMAL(10,2) NOT NULL DEFAULT 0,
    referencia_operacion  VARCHAR(100)  NULL,
    estado                VARCHAR(20)   NOT NULL DEFAULT 'APROBADO',
    id_pedido             BIGINT        NOT NULL,
    id_medio_pago         BIGINT        NOT NULL,
    id_caja               BIGINT        NOT NULL,
    PRIMARY KEY (id_cobro),
    UNIQUE KEY uq_cobro_pedido (id_pedido),
    KEY idx_cobro_medio (id_medio_pago),
    KEY idx_cobro_caja (id_caja),
    CONSTRAINT fk_cobro_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido),
    CONSTRAINT fk_cobro_medio FOREIGN KEY (id_medio_pago)
        REFERENCES medio_pago (id_medio_pago),
    CONSTRAINT fk_cobro_caja FOREIGN KEY (id_caja)
        REFERENCES caja_diaria (id_caja),
    CONSTRAINT chk_cobro_estado CHECK (estado IN ('APROBADO','RECHAZADO')),
    CONSTRAINT chk_cobro_monto CHECK (monto >= 0),
    CONSTRAINT chk_cobro_vuelto CHECK (vuelto >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE comprobante_venta (
    id_comprobante    BIGINT        NOT NULL AUTO_INCREMENT,
    serie             VARCHAR(10)   NOT NULL,
    numero            INT           NOT NULL,
    tipo              VARCHAR(20)   NOT NULL,
    documento_cliente VARCHAR(20)   NULL,
    nombre_cliente    VARCHAR(150)  NULL,
    fecha_emision     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total             DECIMAL(10,2) NOT NULL,
    id_cobro          BIGINT        NOT NULL,
    PRIMARY KEY (id_comprobante),
    UNIQUE KEY uq_comprobante_correlativo (serie, numero),
    UNIQUE KEY uq_comprobante_cobro (id_cobro),
    CONSTRAINT fk_comprobante_cobro FOREIGN KEY (id_cobro)
        REFERENCES cobro (id_cobro),
    CONSTRAINT chk_comprobante_tipo CHECK (tipo IN ('BOLETA','FACTURA')),
    CONSTRAINT chk_comprobante_numero CHECK (numero > 0),
    CONSTRAINT chk_comprobante_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- 5. INVENTARIO Y RECETAS
-- =====================================================================
CREATE TABLE proveedor (
    id_proveedor BIGINT       NOT NULL AUTO_INCREMENT,
    razon_social VARCHAR(150) NOT NULL,
    ruc          VARCHAR(11)  NOT NULL,
    contacto     VARCHAR(150) NULL,
    PRIMARY KEY (id_proveedor),
    UNIQUE KEY uq_proveedor_ruc (ruc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE insumo (
    id_insumo     BIGINT        NOT NULL AUTO_INCREMENT,
    nombre        VARCHAR(100)  NOT NULL,
    unidad_medida VARCHAR(20)   NOT NULL,
    stock_actual  DECIMAL(12,3) NOT NULL DEFAULT 0,
    stock_minimo  DECIMAL(12,3) NOT NULL DEFAULT 0,
    PRIMARY KEY (id_insumo),
    CONSTRAINT chk_insumo_unidad CHECK (unidad_medida IN ('g','ml','unidad')),
    CONSTRAINT chk_insumo_stock_actual CHECK (stock_actual >= 0),
    CONSTRAINT chk_insumo_stock_minimo CHECK (stock_minimo >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE producto_insumo (
    id_receta          BIGINT        NOT NULL AUTO_INCREMENT,
    cantidad_requerida DECIMAL(12,3) NOT NULL,
    id_producto        BIGINT        NOT NULL,
    id_insumo          BIGINT        NOT NULL,
    PRIMARY KEY (id_receta),
    UNIQUE KEY uq_receta_producto_insumo (id_producto, id_insumo),
    KEY idx_receta_insumo (id_insumo),
    CONSTRAINT fk_receta_producto FOREIGN KEY (id_producto)
        REFERENCES producto (id_producto) ON DELETE CASCADE,
    CONSTRAINT fk_receta_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT chk_receta_cantidad CHECK (cantidad_requerida > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE movimiento_inventario (
    id_movimiento BIGINT        NOT NULL AUTO_INCREMENT,
    fecha_hora    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo          VARCHAR(20)   NOT NULL,
    cantidad      DECIMAL(12,3) NOT NULL,
    motivo        VARCHAR(255)  NULL,
    id_insumo     BIGINT        NOT NULL,
    id_proveedor  BIGINT        NULL,
    id_empleado   BIGINT        NOT NULL,
    PRIMARY KEY (id_movimiento),
    KEY idx_mov_insumo (id_insumo),
    KEY idx_mov_proveedor (id_proveedor),
    KEY idx_mov_empleado (id_empleado),
    CONSTRAINT fk_mov_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT fk_mov_proveedor FOREIGN KEY (id_proveedor)
        REFERENCES proveedor (id_proveedor),
    CONSTRAINT fk_mov_empleado FOREIGN KEY (id_empleado)
        REFERENCES empleado (id_empleado),
    CONSTRAINT chk_mov_tipo CHECK (tipo IN ('ENTRADA','SALIDA_VENTA','MERMA','AJUSTE')),
    CONSTRAINT chk_mov_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_mov_proveedor_solo_entrada CHECK (tipo = 'ENTRADA' OR id_proveedor IS NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- 6. DATOS SEMILLA
-- =====================================================================
INSERT INTO medio_pago (id_medio_pago, nombre, requiere_terminal) VALUES
    (1, 'EFECTIVO', FALSE),
    (2, 'TARJETA_IZIPAY', TRUE);

INSERT INTO turno (id_turno, nombre, hora_inicio, hora_fin) VALUES
    (1, 'APERTURA',   '07:00:00', '13:00:00'),
    (2, 'INTERMEDIO', '13:00:00', '17:00:00'),
    (3, 'CIERRE',     '17:00:00', '22:00:00');

INSERT INTO categoria (id_categoria, nombre) VALUES
    (1, 'Bebidas Calientes'),
    (2, 'Bebidas Frías'),
    (3, 'Repostería'),
    (4, 'Café en Grano');

INSERT INTO insumo (id_insumo, nombre, unidad_medida, stock_actual, stock_minimo) VALUES
    (1, 'Granos de café colombiano', 'g',      5000.000, 1000.000),
    (2, 'Leche entera',              'ml',    20000.000, 5000.000),
    (3, 'Vasos 12oz',                'unidad',  500.000,  100.000),
    (4, 'Tapas',                     'unidad',  500.000,  100.000);

-- Usuario administrador inicial: usuario: admin / contraseña: admin123 (BCrypt)
INSERT INTO empleado (id_empleado, nombres, apellidos, usuario, password_hash, cargo_base, estado) VALUES
    (1, 'Administrador', 'General', 'admin',
     '$2b$10$CErp6N3WQ5cASdugqmQaout3tWIczb0infWIPt14vqQhhUmnhzkxa',
     'ADMINISTRADOR', 'ACTIVO');

INSERT INTO producto (id_producto, nombre, descripcion, precio, estado, id_categoria) VALUES
    (1, 'Espresso',      'Café espresso 30 ml',              7.00,  'ACTIVO', 1),
    (2, 'Capuccino',     'Espresso con leche vaporizada',    10.00, 'ACTIVO', 1),
    (3, 'Latte Helado',  'Espresso con leche y hielo',       12.00, 'ACTIVO', 2),
    (4, 'Croissant',     'Croissant de mantequilla',          8.00, 'ACTIVO', 3);

INSERT INTO producto_insumo (cantidad_requerida, id_producto, id_insumo) VALUES
    (18.000, 1, 1),
    (18.000, 2, 1),
    (150.000, 2, 2),
    (1.000,  2, 3),
    (1.000,  2, 4),
    (20.000, 3, 1),
    (200.000, 3, 2),
    (1.000,  3, 3),
    (1.000,  3, 4);

-- =====================================================================
-- FIN DEL SCRIPT
-- =====================================================================
