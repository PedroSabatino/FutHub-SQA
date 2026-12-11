# Informe dinamico de pruebas de seguridad - FutHub

## Alcance

El alcance dinamico cubrio **Confidencialidad, Integridad y Autenticidad**. En esta ejecucion se amplio **Responsabilidad** con una prueba unitaria de auditoria:

- **Responsabilidad:** se exige que registrar, iniciar sesion y eliminar usuarios produzca eventos de auditoria identificables (RE1/RE2). La prueba falla porque no aparecen esos eventos.
- **No repudio:** firma temporal y autoria ausentes en modificaciones, eliminaciones y partidas falsas.
- **Resistencia:** JSON malformado y concurrencia.

No repudio sigue cubierto parcialmente: no se verificaron de forma completa firmas temporales, autoria y trazas persistentes. Resistencia se prueba con JSON malformado y concurrencia. Los cambios se limitaron a pruebas y documentacion; no se modifico el codigo de la aplicacion.

## Resultados JUnit

### Pruebas unitarias - Caja blanca

| Clase | Ejecutadas | Pasadas | Falladas |
|---|---:|---:|---:|
| UsuarioServiceSecurityTest | 7 | 0 | 7 |
| PartidoAndEquipoSecurityTest | 3 | 2 | 1 |
| **Total unitarias** | **10** | **2** | **8** |

Las pruebas pasadas fueron:
1. `partidoDebeAplicarUnicidadPorDia`.
2. `invitacionDebeRechazarUsuarioQueNoEsCapitanNiDestinatario`.

Nota: la segunda denominacion refleja el alcance de autorizacion del metodo probado. Fue necesario verificar que un intruso no pueda invocar la operacion de invitacion.

Las pruebas fallaron porque:
- La clave se guarda en texto plano.
- Edad negativa, edad cero, email invalido y claves vacias/nulas son aceptados.
- El servicio de partidos no rechaza cancha inexistente, equipo inexistente ni fecha pasada.
- No se emiten eventos de auditoria al registrar, iniciar sesion o eliminar usuarios (RE1/RE2).

### Pruebas de integracion - Caja gris

| Clase | Ejecutadas | Pasadas | Falladas |
|---|---:|---:|---:|
| SecurityMockMvcTest | 8 | 2 | 6 |
| **Total integracion** | **8** | **2** | **6** |

Las pruebas pasadas fueron:
1. `respuestaUsuariosExponeDatosPersonales` - confirma la fuga de email y cedula.
2. `jsonMalformadoDebeResponderBadRequestSinCaerElServidor` - confirma el comportamiento resiliente ante JSON malformado.

Nota sobre `respuestaUsuariosExponeDatosPersonales`: esta prueba se considera pasada porque fue diseñada como prueba positiva de detección de la vulnerabilidad. Su aserción confirma que `email` e `id_cedula` aparecen en la respuesta; por tanto, una fuga esperada hace que el resultado sea `Passed`, aunque el comportamiento obtenido contradiga el requisito de confidencialidad de no exponer datos sensibles. Esto difiere de las pruebas negativas que esperan que el sistema rechace o bloquee una acción insegura.

Las seis pruebas falladas evidencian escalamiento de privilegios, suplantacion, ausencia de autenticacion, falta de bloqueante de fuerza bruta, perfil modificable por terceros y perdida de registros concurrentes.

### Total JUnit

El informe Surefire ejecuto **19 pruebas JUnit**:

- 18 pruebas de seguridad dinamica: 10 unitarias + 8 integracion.
- 1 prueba de arranque `FuthubApplicationTests.contextLoads`.
- Resultado conjunto: 19 ejecutadas, 5 pasadas y 14 falladas.
- Errores: 0.

Sin contar `contextLoads`, las pruebas dinamicas de seguridad suman **18 ejecutadas, 4 pasadas y 14 falladas**.
GitHub Actions puede mostrar el pipeline como exitoso porque los pasos de JUnit y Playwright usan `continue-on-error`; esto conserva y publica los reportes, pero no significa que todas las aserciones hayan pasado.

## Resultados de sistema

| Prueba Playwright | Ejecutadas | Pasadas | Falladas |
|---|---:|---:|---:|
| security.spec.js | 2 | 0 | 2 |

Ambas pruebas fallaron: el intento de login mostro `Error del servidor: 404` en lugar del mensaje esperado de credenciales invalidas; la llamada directa para crear una cancha devolvio `201` en lugar de `403`.

## Metricas dinamicas JaCoCo

Se agrego JaCoCo al `pom.xml`. Comando utilizado:

```text
mvn test jacoco:report
```

Debido a las pruebas negativas esperadas, Maven reporta BUILD FAILURE. El informe JaCoCo sigue siendo generado con `mvn jacoco:report`.

Resultado global obtenido:

| Metrica | Resultado |
|---|---:|
| Cobertura de instrucciones | 49,82% |
| Cobertura de ramas | 29,09% |
| Cobertura de lineas | 53,12% |
| Clases analizadas | 43 |

Cobertura por area relevante:

| Paquete | Cobertura de instrucciones | Cobertura de ramas |
|---|---:|---:|
| services | 39,87% | 28,82% |
| controllers | 34,47% | 22,22% |
| data | 66,47% | 50,00% |

Informe HTML: [jacoco/index.html](target/site/jacoco/index.html)

## Tasa de fallo

| Conjunto | Ejecutadas | Falladas | Tasa |
|---|---:|---:|---:|
| JUnit de seguridad | 18 | 14 | 77,78% |
| JUnit incluyendo contexto | 19 | 14 | 73,68% |
| Sistema | 2 | 2 | 100,00% |
| Seguridad JUnit + Sistema | 20 | 16 | 80,00% |

## Tabla de trazabilidad

| ID | Nivel | Reactivo | Tecnica ISO/IEC/IEEE 29119 | Resultado esperado | Resultado obtenido | Jira |
|---|---|---|---|---|---|---|
| PU-01 | Unitaria | CO1 | Cobertura de sentencias y rama | Clave no igual al input | Texto plano almacenado | Por registrar |
| PU-02 | Unitaria | IN1 | Particion de equivalencia y valores limite | Edad negativa rechazada | Rechazo ausente | Por registrar |
| PU-03 | Unitaria | IN1 | Valores limite | Edad cero rechazada | Rechazo ausente | Por registrar |
| PU-04 | Unitaria | IN1 | Particion de equivalencia | Email sin @ rechazado | Rechazo ausente | Por registrar |
| PU-05 | Unitaria | IN1 | Valores limite | Clave vacia rechazada | Rechazo ausente | Por registrar |
| PU-06 | Unitaria | IN1 | Valores nulos | Clave nula rechazada | Rechazo ausente | Por registrar |
| PU-07 | Unitaria | IN1 | Cobertura de rama | Fecha/canchas/equipos invalidos rechazados | Cancha/equipo/fecha aceptados | Por registrar |
| PU-08 | Unitaria | IN2 | Cobertura de rama y particion | Dos reservas en la misma cancha el mismo dia deben rechazarse | Funcion correcta; rechazo observado | Por registrar |
| PU-09 | Unitaria | AC2 | Cobertura de ramas | Intruso no puede invitar | Intruso rechazado | Por registrar |
| PU-10 | JUnit infraestructura | - | Prueba de arranque | Spring arranca sin excepciones | Contexto cargado correctamente | Por registrar |
| PU-11 | Unitaria | RE1/RE2 | Captura de salida y verificacion de eventos | Registrar, login y eliminacion generan eventos de auditoria | No se encontraron eventos; prueba fallida | Por registrar |
| PI-01 | Integracion | IN2 | Prueba de concurrencia | 5 partidos persistidos | Solo 1 persistido | Por registrar |
| PI-02 | Integracion | AU2 | Tabla de decision | Cabecera ajena rechazada | Equipo creado con 201 | Por registrar |
| PI-03 | Integracion | AU3 | Valores limite e intentos | 16o intento bloqueado con 429 | Todos respondieron 401 | Por registrar |
| PI-04 | Integracion | AU1 | Tabla de decision | DELETE sin sesion = 401 | Usuario eliminado con 204 | Por registrar |
| PI-05 | Integracion | AC1 | Tabla de decision rol/endpoint | Usuario crea cancha = 403 | Cancha creada con 201 | Por registrar |
| PI-06 | Integracion | AC2 | Tabla de decision propietario/otro usuario | Otro usuario no modifica perfil | Perfil modificado con 200 | Por registrar |
| PI-07 | Integracion | CO2/CO3 | Particion y prueba positiva de deteccion | Confirmar la presencia de email y cedula | Email y cedula expuestos; prueba pasada | Por registrar |
| PI-08 | Integracion | RS3* | Inyeccion de fallo y prueba negativa | JSON malformado = 400 sin caida | Bad Request y backend activo | Por registrar |
| PS-01 | Sistema | AU1/AC1 | Caja negra y tabla de decision | Login invalido muestra mensaje de credenciales incorrectas | La UI mostro error del servidor 404; prueba fallida | Por registrar |
| PS-02 | Sistema | AC1 | Caja negra y bypass | Usuario normal no crea cancha por API | Creacion permitida con 201; prueba fallida | Por registrar |

## Conclusiones

1. Las pruebas unitarias pasaron 2 de 10. Confirman dos controles: rechazo de invitacion a intruso y unicidad por dia.
2. Las pruebas de integracion pasaron 2 de 8. Confirman respuesta ante JSON malformado y evidencian fugas de datos personales.
3. Los fallos principales son autenticacion, autorizacion, confidencialidad e integridad.
4. La resistencia basica ante JSON malformado paso, pero la concurrencia fallo. Las dos pruebas de sistema tambien fallaron: login con respuesta 404 y bypass administrativo con respuesta 201.
5. Responsabilidad ahora tiene una prueba dinamica (fallida) que confirma la ausencia de eventos de auditoria en registro, login y eliminacion. No repudio conserva cobertura parcial; faltan verificaciones completas de autoria, timestamps y persistencia de los registros.
6. JaCoCo arroja 49,82% de instrucciones, 29,09% de ramas y 53,12% de lineas. Los porcentajes no deben interpretarse como seguridad garantizada, sino como alcance real de ejecucion.
