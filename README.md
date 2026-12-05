# Trabajo Práctico 2: MapReduce con Hazelcast

Consultas MapReduce sobre los censos de arbolado de Buenos Aires y Vancouver, hechas con Hazelcast 3.7 para la materia
Programación de Objetos Distribuidos (POD) del ITBA, grupo 5 (`tp2-g5`), 2022. Los nodos del cluster corren el
servidor; el cliente lee los CSV, carga los datos en el cluster, corre la consulta y escribe el resultado en un CSV y
los tiempos en un archivo de texto.

Estado: trabajo práctico terminado, no se mantiene. En 2026 se corrigieron la consulta 2 (tomaba el mayor conteo
parcial de un solo chunk del combiner en vez de sumar los de todos, así que devolvía otra calle), la consulta 3
(acumulaba los diámetros en un `long` y perdía sus decimales), el orden de las consultas 1 y 3 (ordenaban por el valor
truncado pero imprimían el redondeado), `-DinPath` (se ignoraba y los CSV se leían de adentro del jar), la codificación
de los CSV, la limpieza del cluster cuando el cliente falla y la validación de los parámetros; también se agregaron
tests y una prueba end-to-end en CI.

## Requisitos

- JDK 8 (CI compila y prueba con Temurin 8; versiones posteriores no están probadas)
- Maven 3
- Python 3, solo para la prueba end-to-end

## Compilación

Desde la raíz del repositorio:

```bash
mvn clean package
```

Esto corre los tests de `api/` y `client/` y genera:

- `server/target/tp2hazelcast-server-1.0-SNAPSHOT-bin.tar.gz`
- `client/target/tp2hazelcast-client-1.0-SNAPSHOT-bin.tar.gz`

Después, `e2e/run.sh` levanta un nodo en `127.0.0.1`, corre las cinco consultas para las dos ciudades con los scripts
del cliente y compara cada `queryN.csv` con el resultado que calcula `e2e/expected.py` directamente de los CSV, sin el
código Java. CI corre los tests y esta prueba en cada push.

## Servidor (nodos del cluster)

```bash
cd server/target
tar -xzf tp2hazelcast-server-1.0-SNAPSHOT-bin.tar.gz
cd tp2hazelcast-server-1.0-SNAPSHOT
./run-server.sh -Di='192.168.0.*'
```

Opciones:

- `-Di=interfaces`: interfaces de red en las que escucha el nodo, separadas por `;`. La configuración por defecto
  ([`server/src/main/resources/hazelcast.xml`](server/src/main/resources/hazelcast.xml)) solo acepta `192.168.0.*`, así
  que en otra red hay que pasar esta opción (por ejemplo `-Di=127.0.0.1` para probar en una sola máquina).
- `-DhzPath=archivo`: otro `hazelcast.xml` para configurar el cluster.

Los nodos se descubren por multicast y usan el grupo `tp2-g5`.

## Cliente

```bash
cd client/target
tar -xzf tp2hazelcast-client-1.0-SNAPSHOT-bin.tar.gz
cd tp2hazelcast-client-1.0-SNAPSHOT
./query1 -Dcity=BUE -Daddresses='127.0.0.1:5701' -DinPath=../../src/main/resources -DoutPath=.
```

Parámetros comunes a todas las consultas:

- `-Dcity=BUE|VAN`: ciudad sobre la que se corre la consulta
- `-Daddresses='xx.xx.xx.xx:XXXX;yy.yy.yy.yy:YYYY'`: direcciones de los nodos
- `-DinPath=directorio`: directorio con los CSV de la ciudad (`arbolesBUE.csv` y `barriosBUE.csv`, o `arbolesVAN.csv` y
  `barriosVAN.csv`). Se leen del disco: los de Buenos Aires como Windows-1252 y los de Vancouver como UTF-8
- `-DoutPath=directorio`: directorio donde se escriben `queryN.csv` (en UTF-8) y `timeN.txt`

Los CSV de entrada están en [`client/src/main/resources/`](client/src/main/resources/) (los de árboles pesan 39 MB y
26 MB; no se incluyen en el jar), que desde `client/target/tp2hazelcast-client-1.0-SNAPSHOT` es
`-DinPath=../../src/main/resources`. `download-files.sh <usuario>` los copia por `scp` al directorio actual desde el
servidor de la materia, que requiere cuenta del ITBA.

Si falta un parámetro, tiene un valor inválido o el directorio de `-DinPath` no tiene los CSV, el cliente lo informa y
termina con error antes de conectarse. El cliente carga los árboles en la lista `tree-list` (y las poblaciones en el
mapa `populations-map` en la consulta 1), y al terminar, aunque falle, borra solo esos objetos y su job tracker.

Consultas:

| Script | Parámetros extra | Resultado |
|--------|------------------|-----------|
| `query1` | | Árboles por habitante de cada barrio |
| `query2` | `-Dmin=n` | Calle con más árboles de cada barrio, para barrios con al menos `n` árboles en esa calle |
| `query3` | `-Dn=n` | Las `n` especies con mayor diámetro promedio |
| `query4` | `-Dmin=n -Dname='especie'` | Pares de barrios con al menos `n` árboles de la especie |
| `query5` | | Pares de barrios con la misma cantidad de miles de árboles |

Si el nombre de la especie tiene espacios, va entre comillas.

Las consultas 1 y 3 truncan los valores a dos decimales (no redondean) y los escriben con punto decimal. Ordenan por ese
mismo valor truncado, de mayor a menor, y desempatan alfabéticamente; la consulta 3 corta en `n` después de ordenar.
En la consulta 2, si dos calles de un barrio empatan, se muestra la primera alfabéticamente.

## Estructura

- `api/`: modelos, mappers, combiners, reducers, collators y sus tests
- `server/`: nodo Hazelcast y su configuración
- `client/`: cliente, parsers de CSV, escritores de resultados, sus tests y scripts (`src/main/assembly/overlay/`)
- `e2e/`: prueba end-to-end

## Licencia

[MIT](LICENSE)
