# FARMASTOCK

Muchas farmacias de barrio pequeñas administran su inventario de medicamentos de forma manual,
mediante cuadernos de registro u hojas de cálculo aisladas. Esta forma de trabajo dificulta conocer
con precisión qué productos están próximos a vencer, cuántas unidades hay disponibles de cada
referencia y cuáles ya no deberían venderse por haber superado su fecha de vencimiento.

**FARMASTOCK** es un programa de escritorio en Java (Swing) que resuelve este problema. Permite
registrar medicamentos, venderlos, controlar el stock y ver rápidamente cuáles están vencidos o por
vencer. Los datos se guardan en una base de datos **SQLite** (un único archivo, sin instalar ningún servidor) y se
respaldan automáticamente en un archivo CSV que puedes abrir con Excel.

## ¿Qué puede hacer?

- Agregar, buscar, vender y eliminar medicamentos.
- Ver el inventario en una tabla ordenable, con colores según el estado de cada producto.
- Consultar los medicamentos próximos a vencer.
- Agrupar los medicamentos por categoría.
- Ver gráficos: stock por categoría y estado general del inventario.
- Importar y exportar el inventario en formato CSV.

## Requisitos

- **Java 17 o superior** (JDK). El proyecto compila con nivel de compatibilidad Java 17, según `pom.xml`.
- Un IDE como IntelliJ IDEA o NetBeans, o Maven desde terminal.
- Internet solo la primera vez: Maven descarga el driver de SQLite (`sqlite-jdbc`). Después funciona sin conexión.

## Cómo ejecutarlo

1. Descarga o clona el proyecto:
   ```
   git clone https://github.com/AnabelGalindo/FARMACIA.git
   ```
2. Ábrelo en tu IDE como proyecto Maven y espera a que se descarguen las dependencias.
3. Ejecuta la clase `Main`.

> El programa busca sus archivos en la carpeta desde donde se ejecuta:
> - `farmastock.db`: la base de datos (se crea sola si no existe).
> - `medicamentos.csv`: el respaldo legible.

## Cómo usarlo

Al iniciar verás una pantalla de acceso (usuario `admin`). Después se abre la aplicación, con un
menú lateral para moverte entre cuatro secciones:

| Sección | Qué muestra |
| --- | --- |
| **Panel principal** | Indicadores (medicamentos, unidades, valor del inventario, alertas), gráficos de stock por categoría y estado general, lista de productos que requieren atención y resumen por almacén. |
| **Inventario** | Tabla ordenable con búsqueda en vivo (por ID, nombre, categoría o almacén), filtros por estado (Todos, Vigentes, Por vencer, Vencidos) y acciones sobre la fila seleccionada. |
| **Almacenes** | Los productos de cada almacén (1, 2 y 3) con su stock y valor. |
| **Reportes** | Gráficos, medicamentos agrupados por categoría y próximos a vencer en el plazo (días) que indiques. |

### Acciones del inventario

| Acción | Qué hace |
| --- | --- |
| **Agregar medicamento** | Pide ID (se propone el siguiente libre), nombre, categoría, precio, cantidad y fecha de vencimiento (se elige en un calendario). El ID no puede repetirse. |
| **Editar** | Doble clic en una fila, Enter, o el botón **Editar**. |
| **Vender** | Descuenta unidades del stock; muestra el total a cobrar antes de confirmar. |
| **Eliminar** | Quita el medicamento seleccionado, previa confirmación (también con la tecla Supr). |
| **Buscar** | Escribe en la barra de búsqueda; la tabla se filtra mientras escribes (ignora tildes y mayúsculas). |
| **Importar / Exportar CSV** | Importar **reemplaza** el inventario actual; exportar guarda una copia donde elijas. |
| **Menú contextual** | Clic derecho sobre una fila para editar, vender o eliminar. |

Atajos: `Ctrl+N` agregar · `Ctrl+F` buscar · `Ctrl+S` guardar · `Ctrl+1…4` cambiar de sección.

### Estados

- 🔴 **Vencido:** el medicamento ya pasó su fecha de vencimiento.
- 🟠 **Por vencer:** vence en los próximos 30 días.
- 🟢 **Vigente:** más de 30 días para vencer.

### Reglas de venta

El programa no permite vender cuando:

- el medicamento está **vencido**,
- se pide **más cantidad** de la que hay en stock, o
- la cantidad es **cero o negativa**.

En esos casos muestra un mensaje de error y no modifica el inventario.

## Base de datos y respaldo

- **`farmastock.db`** es la fuente principal. Cada cambio (agregar, editar, vender, eliminar, importar)
  se guarda aquí al instante. No hace falta un botón de guardar.
- **`medicamentos.csv`** es un respaldo que se reescribe después de cada cambio, así que siempre refleja el
  inventario actual. Puedes abrirlo con Excel. Si el respaldo no se puede escribir (por ejemplo, porque el
  archivo está abierto en Excel), el cambio igual queda guardado y el programa te avisa.
- **Guardar respaldo** (menú lateral o `Ctrl+S`) vuelve a escribir el CSV a mano.
- **Exportar CSV** guarda una copia en la ubicación que elijas sin cambiar el respaldo principal.
- **Importar CSV** reemplaza el inventario por el contenido de otro archivo. Las filas con errores se omiten
  y el programa muestra el detalle.

### Primera ejecución y migración

Si existe `medicamentos.csv` y todavía no existe `farmastock.db`, el programa importa el CSV a la base
de datos una sola vez. En las siguientes ejecuciones no vuelve a importarlo, así que un medicamento que
eliminaste no reaparece.

### Recuperar datos

- Si `farmastock.db` se daña o se borra, cierra el programa, cópialo de nuevo desde tu respaldo y usa
  **Importar CSV** con `medicamentos.csv`.
- Para revisar la base directamente puedes usar [DB Browser for SQLite](https://sqlitebrowser.org/).

## Formato del archivo CSV

El respaldo `medicamentos.csv` (y los archivos que exportes o importes) tiene una fila de encabezado y una fila por medicamento:

```csv
id,nombre,categoria,precio,cantidad,fechaVencimiento,ubicacion
1,Paracetamol,Analgésicos,10.0,11,2027-11-22,Almacén 1
```

- `precio`: número con punto decimal, con dos decimales como máximo (se muestra en soles, S/).
- `fechaVencimiento`: formato `aaaa-mm-dd`.
- `ubicacion`: se calcula automáticamente a partir de la fecha de vencimiento. También se pueden importar archivos anteriores de 6 columnas.

### Asignación automática de almacén

- **Almacén 1:** medicamentos normales, con más de 30 días para vencer.
- **Almacén 2:** medicamentos que vencen dentro de los próximos 30 días.
- **Almacén 3:** medicamentos vencidos. Se pueden registrar o importar para controlarlos, pero el sistema impide venderlos.

La ubicación se calcula automáticamente a partir de la fecha y se actualiza al volver a mostrar el inventario cuando cambia el estado del medicamento.
- Si importas un archivo con filas inválidas (datos incorrectos o ID repetido), esas filas se omiten
  y el programa te muestra un aviso con el detalle.
