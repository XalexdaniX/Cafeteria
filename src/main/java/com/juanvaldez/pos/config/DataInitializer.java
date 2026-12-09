package com.juanvaldez.pos.config;

import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos semilla idempotentes. Si el esquema ya fue cargado con schema.sql,
 * todas las comprobaciones de "count() > 0" evitan duplicados.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final MedioPagoRepository medioPagoRepository;
    private final TurnoRepository turnoRepository;
    private final CategoriaRepository categoriaRepository;
    private final InsumoRepository insumoRepository;
    private final EmpleadoRepository empleadoRepository;
    private final ProductoRepository productoRepository;
    private final ProductoInsumoRepository productoInsumoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(MedioPagoRepository medioPagoRepository,
                           TurnoRepository turnoRepository,
                           CategoriaRepository categoriaRepository,
                           InsumoRepository insumoRepository,
                           EmpleadoRepository empleadoRepository,
                           ProductoRepository productoRepository,
                           ProductoInsumoRepository productoInsumoRepository,
                           PasswordEncoder passwordEncoder) {
        this.medioPagoRepository = medioPagoRepository;
        this.turnoRepository = turnoRepository;
        this.categoriaRepository = categoriaRepository;
        this.insumoRepository = insumoRepository;
        this.empleadoRepository = empleadoRepository;
        this.productoRepository = productoRepository;
        this.productoInsumoRepository = productoInsumoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedMediosPago();
        seedTurnos();
        seedCategorias();
        seedInsumos();
        seedAdmin();
        seedProductosYRecetas();
    }

    private void seedMediosPago() {
        if (medioPagoRepository.count() > 0) return;
        medioPagoRepository.save(medio(NombreMedioPago.EFECTIVO, false));
        medioPagoRepository.save(medio(NombreMedioPago.TARJETA_IZIPAY, true));
    }

    private MedioPago medio(NombreMedioPago nombre, boolean requiereTerminal) {
        MedioPago medio = new MedioPago();
        medio.setNombre(nombre);
        medio.setRequiereTerminal(requiereTerminal);
        return medio;
    }

    private void seedTurnos() {
        if (turnoRepository.count() > 0) return;
        turnoRepository.save(turno(NombreTurno.APERTURA, "07:00", "13:00"));
        turnoRepository.save(turno(NombreTurno.INTERMEDIO, "13:00", "17:00"));
        turnoRepository.save(turno(NombreTurno.CIERRE, "17:00", "22:00"));
    }

    private Turno turno(NombreTurno nombre, String inicio, String fin) {
        Turno turno = new Turno();
        turno.setNombre(nombre);
        turno.setHoraInicio(java.time.LocalTime.parse(inicio));
        turno.setHoraFin(java.time.LocalTime.parse(fin));
        return turno;
    }

    private void seedCategorias() {
        if (categoriaRepository.count() > 0) return;
        for (String nombre : List.of("Bebidas Calientes", "Bebidas Frías", "Repostería", "Café en Grano")) {
            categoriaRepository.save(new Categoria(nombre));
        }
    }

    private void seedInsumos() {
        if (insumoRepository.count() > 0) return;
        insumoRepository.save(insumo("Granos de café colombiano", UnidadMedida.g,
                new BigDecimal("5000"), new BigDecimal("1000")));
        insumoRepository.save(insumo("Leche entera", UnidadMedida.ml,
                new BigDecimal("20000"), new BigDecimal("5000")));
        insumoRepository.save(insumo("Vasos 12oz", UnidadMedida.unidad,
                new BigDecimal("500"), new BigDecimal("100")));
        insumoRepository.save(insumo("Tapas", UnidadMedida.unidad,
                new BigDecimal("500"), new BigDecimal("100")));
    }

    private Insumo insumo(String nombre, UnidadMedida unidad, BigDecimal stock, BigDecimal minimo) {
        Insumo insumo = new Insumo();
        insumo.setNombre(nombre);
        insumo.setUnidadMedida(unidad);
        insumo.setStockActual(stock);
        insumo.setStockMinimo(minimo);
        return insumo;
    }

    private void seedAdmin() {
        if (empleadoRepository.count() > 0) return;
        Empleado admin = new Empleado();
        admin.setNombres("Administrador");
        admin.setApellidos("General");
        admin.setUsuario("admin");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setCargoBase("ADMINISTRADOR");
        admin.setEstado(EstadoEmpleado.ACTIVO);
        empleadoRepository.save(admin);
    }

    private void seedProductosYRecetas() {
        if (productoRepository.count() > 0) return;
        Categoria calientes = categoriaRepository.findByNombre("Bebidas Calientes").orElse(null);
        Categoria frias = categoriaRepository.findByNombre("Bebidas Frías").orElse(null);
        Categoria reposteria = categoriaRepository.findByNombre("Repostería").orElse(null);
        if (calientes == null || frias == null || reposteria == null) return;

        List<Insumo> insumos = insumoRepository.findAllByOrderByNombreAsc();
        Insumo granos = buscarInsumo(insumos, "Granos de café colombiano");
        Insumo leche = buscarInsumo(insumos, "Leche entera");
        Insumo vasos = buscarInsumo(insumos, "Vasos 12oz");
        Insumo tapas = buscarInsumo(insumos, "Tapas");

        Producto espresso = producto("Espresso", "Café espresso 30 ml", "7.00", calientes);
        Producto capuccino = producto("Capuccino", "Espresso con leche vaporizada", "10.00", calientes);
        Producto latte = producto("Latte Helado", "Espresso con leche y hielo", "12.00", frias);
        producto("Croissant", "Croissant de mantequilla", "8.00", reposteria);

        if (granos != null) {
            receta(espresso, granos, "18");
            receta(capuccino, granos, "18");
            receta(latte, granos, "20");
        }
        if (leche != null) {
            receta(capuccino, leche, "150");
            receta(latte, leche, "200");
        }
        if (vasos != null) {
            receta(capuccino, vasos, "1");
            receta(latte, vasos, "1");
        }
        if (tapas != null) {
            receta(capuccino, tapas, "1");
            receta(latte, tapas, "1");
        }
    }

    private Insumo buscarInsumo(List<Insumo> insumos, String nombre) {
        return insumos.stream().filter(i -> i.getNombre().equalsIgnoreCase(nombre)).findFirst().orElse(null);
    }

    private Producto producto(String nombre, String descripcion, String precio, Categoria categoria) {
        Producto producto = new Producto();
        producto.setNombre(nombre);
        producto.setDescripcion(descripcion);
        producto.setPrecio(new BigDecimal(precio));
        producto.setCategoria(categoria);
        producto.setEstado(EstadoProducto.ACTIVO);
        return productoRepository.save(producto);
    }

    private void receta(Producto producto, Insumo insumo, String cantidad) {
        ProductoInsumo receta = new ProductoInsumo();
        receta.setProducto(producto);
        receta.setInsumo(insumo);
        receta.setCantidadRequerida(new BigDecimal(cantidad));
        productoInsumoRepository.save(receta);
    }
}
