# ☕ Juan Valdez Café (Pardo 200) · Sistema de Gestión Operativa

Aplicación web monolítica para la operación diaria de la cafetería: catálogo, toma de pedidos, barra, cobro/caja, inventario con recetas y kardex, y personal con turnos multifuncionales.

**Stack:** Java 21 · Spring Boot 3.3.5 · Spring MVC · Spring Data JPA (Hibernate) · Thymeleaf · Tailwind CSS (CDN) · MySQL 8.

---

## 1. Requisitos

- **JDK 21** (`java -version`).
- **MySQL 8.0.16 o superior** en `localhost:3306`.
- No necesitas instalar Maven: el proyecto incluye **Maven Wrapper** (`mvnw.cmd`).
- Conexión a Internet en el navegador para cargar Tailwind desde su CDN.

---

## 2. Preparar la base de datos

> ⚠️ `schema.sql` **elimina y recrea** las tablas de la base `juanvaldez`. Úsalo solo para la instalación inicial o para reiniciar datos de prueba.

### Opción A · MySQL Workbench
1. Abre una conexión a tu servidor local.
2. Abre el archivo **`schema.sql`** de la raíz del proyecto.
3. Ejecútalo completo (rayo ⚡).

### Opción B · Línea de comandos
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < schema.sql
```

El script crea la base `juanvaldez`, las **15 tablas** con sus claves foráneas y `CHECK`, y los datos semilla:
- 2 medios de pago (Efectivo / Tarjeta Izipay).
- 3 turnos (Apertura, Intermedio, Cierre).
- 4 categorías, 4 insumos y 4 productos con sus recetas.
- Usuario administrador inicial.

---

## 3. Configurar credenciales y ejecutar

La aplicación lee las credenciales de las variables de entorno `DB_USER` y `DB_PASSWORD`
(por defecto `root` y contraseña vacía). En PowerShell:

```powershell
$env:DB_USER     = "root"
$env:DB_PASSWORD = "TU_CONTRASEÑA"

.\mvnw.cmd spring-boot:run
```

> **Alternativa local:** cree `src/main/resources/application-local.properties` con:
> ```properties
> spring.datasource.username=root
> spring.datasource.password=TU_CONTRASEÑA
> ```
> Ese archivo está en `.gitignore` y **nunca se sube al repositorio**, así que cada
> colaborador puede usar su propia contraseña sin afectar a los demás. Si no existe,
> la aplicación usa las variables de entorno o los valores por defecto.

Alternativa con el JAR ya compilado:

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\pos-cafeteria-1.0.0.jar
```

Abre **http://localhost:8080**.

### Acceso inicial
| Usuario | Contraseña |
|---------|------------|
| `admin` | `admin123` |

> El rol operativo (Cajero / Barista / Administrador) se resuelve desde la **asignación de turno del día**.
> Sin turno asignado, un usuario con cargo base `ADMINISTRADOR` conserva el rol administrador.
> Para probar cajero/barista, asigna turnos en **Turnos** con la fecha de hoy.

### Permisos por puesto

El menú se adapta al puesto y el servidor valida la misma matriz (una URL directa a un módulo no permitido redirige a *Acceso no permitido*).

| Módulo | Administrador | Cajero | Barista |
|--------|:---:|:---:|:---:|
| Inicio | ✅ | ✅ | ✅ |
| Pedidos (toma / historial) | ✅ | ✅ | — |
| Barra (preparación) | ✅ | — | ✅ |
| Cobro y caja | ✅ | ✅ | — |
| Inventario (stock / kardex) | ✅ | — | ✅ |
| Entradas, mermas, ajustes, proveedores, recetas | ✅ | — | — |
| Turnos y catálogo | ✅ | — | — |

Un usuario autenticado **sin turno hoy** solo puede ver el panel de inicio hasta que se le asigne un turno.

---

## 4. Módulos

| Módulo | Ruta | Descripción |
|--------|------|-------------|
| Inicio | `/inicio` | Estado de caja, cola de barra, alertas de stock y últimos pedidos. |
| Pedidos | `/pedidos` | Toma de pedido tipo POS con cantidades y observaciones por producto. |
| Barra | `/pedidos/barra` | Cola de preparación con avance de estados. |
| Cobro | `/cobros/{pedidoId}` | Efectivo (monto recibido + vuelto) o Izipay (referencia obligatoria), comprobante correlativo. |
| Caja | `/caja` | Apertura, resumen por medio de pago, cierre/arqueo e historial. |
| Inventario | `/inventario` | Entradas, mermas, ajustes, proveedores, kardex y alertas dinámicas. |
| Recetas | `/inventario/recetas` | Insumos requeridos por producto; descuento automático al vender. |
| Turnos | `/turnos` | Asignación semanal, puestos y asistencia, con validación de solapamiento. |
| Catálogo | `/catalogo` | Alta/edición de productos y categorías, activación/desactivación. |

---

## 5. Reglas de negocio implementadas

- Solo se ofrecen **productos ACTIVOS** en la toma de pedidos.
- Los **totales se recalculan en el servidor** con los precios de la base de datos.
- No se puede cobrar sin una **caja ABIERTA**.
- **Efectivo:** `montoRecibido >= total`; se calcula y registra el **vuelto**.
- **Izipay:** exige **referencia de operación** del terminal externo.
- **Comprobante** con serie `B001` / `F001` y correlativo automático.
- La venta **descuenta inventario según la receta**, sin dejar stock negativo; si falta, deja el insumo en 0 y muestra advertencias.
- Las **alertas de stock** se calculan dinámicamente (`stock_actual <= stock_minimo`) y se muestran como badge persistente.
- No se permiten **turnos solapados** para el mismo empleado en la misma fecha.
- Operaciones compuestas (`@Transactional`): cobro + comprobante + descuento de inventario.

---

## 6. Arquitectura

```
src/main/java/com/juanvaldez/pos/
├── controller/   # MVC: solo orquesta, sin SQL ni reglas complejas
├── service/      # Reglas de negocio y transacciones
├── repository/   # Spring Data JPA
├── model/        # Entidades JPA + enums
├── dto/          # Objetos de transferencia internos
├── config/       # Sesión, PasswordEncoder, datos semilla, advice de vistas
└── exception/    # ReglaNegocioException
src/main/resources/
├── templates/    # Thymeleaf (fragments + una vista por pantalla)
├── db/schema.sql # Copia de referencia del esquema (no se ejecuta automáticamente)
└── application.properties
```

- `spring.jpa.hibernate.ddl-auto=none`: **Hibernate no modifica el esquema**; la fuente de verdad es `schema.sql`.
- `open-in-view=false`: las asociaciones necesarias se cargan de forma anticipada (`EAGER`) dentro de las transacciones de servicio.
- Login por **sesión HTTP** (`HttpSession`) con contraseñas **BCrypt** (`spring-security-crypto`, sin el stack completo de Spring Security).
- El acceso por puesto se aplica con `SessionInterceptor` (autenticación) + `RolInterceptor` (autorización por URL).

---

## 7. Pruebas

```powershell
.\mvnw.cmd test
```

Incluye **41 pruebas unitarias** (sin base de datos) sobre:
- Cálculo de subtotales/totales y validación de productos activos.
- Vuelto, efectivo insuficiente, referencia Izipay, pedido ya pagado y correlativo del comprobante.
- Descuento por receta, stock insuficiente sin negativos, entradas, mermas y ajustes.
- Arqueo de caja, diferencia, efectivo esperado y apertura única.
- Solapamiento de turnos y matriz de permisos por puesto.

---

## 8. Solución de problemas

| Síntoma | Causa / solución |
|---------|------------------|
| `Access denied for user 'root'@'localhost'` | Define `DB_USER` / `DB_PASSWORD` correctos antes de arrancar. |
| `Unknown database 'juanvaldez'` | Ejecuta `schema.sql` completo. |
| `Table 'juanvaldez.xxx' doesn't exist` | El script no se ejecutó por completo o se ejecutó en otra base. |
| Página sin estilos | Tailwind se carga por CDN; verifica conexión a Internet. |
| No aparece el menú de cajero/barista | Asigna un turno con la fecha de hoy en **Turnos**. |
| El puerto 8080 está ocupado | Cambia `server.port` en `src/main/resources/application.properties`. |

---

## 9. Reiniciar datos de prueba

Vuelve a ejecutar `schema.sql`. Esto **borra** todos los pedidos, cobros, cajas y movimientos, y restaura catálogo, insumos, recetas y el usuario `admin`.
