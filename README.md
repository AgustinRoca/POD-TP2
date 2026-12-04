# Trabajo Práctico 2: MapReduce con Hazelcast

Consultas MapReduce sobre los censos de arbolado de Buenos Aires y Vancouver, hechas con Hazelcast 3.6 para la materia
Programación de Objetos Distribuidos (POD) del ITBA, grupo 5 (`tp2-g5`), 2022. Los nodos del cluster corren el
servidor; el cliente lee los CSV, carga los datos en el cluster, corre la consulta y escribe el resultado en un CSV y
los tiempos en un archivo de texto.

Estado: trabajo práctico terminado, no se mantiene.

## Requisitos

- JDK 8 o posterior (el código compila con `source`/`target` 1.8)
- Maven 3

## Compilación

Desde la raíz del repositorio:

```bash
mvn clean package
```

Esto corre los tests de `api/` y genera:

- `server/target/tp2hazelcast-server-1.0-SNAPSHOT-bin.tar.gz`
- `client/target/tp2hazelcast-client-1.0-SNAPSHOT-bin.tar.gz`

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
./query1 -Dcity=BUE -Daddresses='127.0.0.1:5701' -DinPath=. -DoutPath=.
```

Parámetros comunes a todas las consultas:

- `-Dcity=BUE|VAN`: ciudad sobre la que se corre la consulta
- `-Daddresses='xx.xx.xx.xx:XXXX;yy.yy.yy.yy:YYYY'`: direcciones de los nodos
- `-DinPath=directorio`: directorio con `arbolesBUE.csv`, `arbolesVAN.csv`, `barriosBUE.csv` y `barriosVAN.csv`
- `-DoutPath=directorio`: directorio donde se escriben `queryN.csv` y `timeN.txt`

Los CSV de entrada están en [`client/src/main/resources/`](client/src/main/resources/) (los de árboles pesan 39 MB y
26 MB). `download-files.sh <usuario>` los copia por `scp` desde el servidor de la materia, que requiere cuenta del ITBA.

Consultas:

| Script | Parámetros extra | Resultado |
|--------|------------------|-----------|
| `query1` | | Árboles por habitante de cada barrio |
| `query2` | `-Dmin=n` | Calle con más árboles de cada barrio, para barrios con al menos `n` árboles en esa calle |
| `query3` | `-Dn=n` | Las `n` especies con mayor diámetro promedio |
| `query4` | `-Dmin=n -Dname='especie'` | Pares de barrios con al menos `n` árboles de la especie |
| `query5` | | Pares de barrios con la misma cantidad de miles de árboles |

Si el nombre de la especie tiene espacios, va entre comillas.

## Estructura

- `api/`: modelos, mappers, combiners, reducers, collators y sus tests
- `server/`: nodo Hazelcast y su configuración
- `client/`: cliente, parsers de CSV, escritores de resultados y scripts (`src/main/assembly/overlay/`)

## Licencia

[MIT](LICENSE)
