# Informe dinamico de pruebas de seguridad - FutHub

## Alcance

El alcance dinamico cubrio **Confidencialidad, Integridad y Autenticidad**. De forma parcial tambien cubrio:

- **Responsabilidad:** ausencia de auditoria al registrar, iniciar sesion y eliminar usuarios.
- **No repudio:** firma temporal y autoria ausentes en modificaciones, eliminaciones y partidas falsas.
- **Resistencia:** JSON malformado y concurrencia.

La cobertura de las tres ultimas subcaracteristicas fue parcial: el alcance principal no incluyo capturas de logs ni inspecciones completas de timestamps. Se justificaron con las pruebas ejecutables disponibles y debe completarse con ListAppender y verificacion de metadatos persistidos.

## Resultados JUnit

### Pruebas unitarias - Caja blanca

| Clase | Ejecutadas | Pasadas | Falladas |
|---|---:|---:|---:|
| UsuarioServiceSecurityTest | 6 | 0 | 6 |
| PartidoAndEquipoSecurityTest | 3 | 2 | 1 |
| **Total unitarias** | **9** | **2** | **7** |

Las pruebas pasadas fueron:
1. `partidoDebeAplicarUnicidadPorDia`.
2. `invitacionDebeRechazarUsuarioQueNoEsCapitanNiDestinatario`.

Nota: la segunda denominacion refleja el alcance de autorizacion del metodo probado. Fue necesario verificar que un intruso no pueda invocar la operacion de invitacion.

Las pruebas fallaron porque:
- La clave se guarda en texto plano.
- Edad negativa, edad cero, email invalido y claves vacias/nulas son aceptados.
- El servicio de partidos no rechaza cancha inexistente, equipo inexistente ni fecha pasada.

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

El informe Surefire ejecuto **18 pruebas JUnit**:

- 17 pruebas de seguridad dinamica: 9 unitarias + 8 integracion.
- 1 prueba de arranque `FuthubApplicationTests.contextLoads`.
- Resultado conjunto: 18 ejecutadas, 5 pasadas y 13 falladas.
- Errores: 0.

Sin contar `contextLoads`, las pruebas dinamicas de seguridad suman **17 ejecutadas, 4 pasadas y 13 falladas**.

## Resultados de sistema

| Prueba Playwright | Ejecutadas | Pasadas | Falladas |
|---|---:|---:|---:|
| security.spec.js | 2 | 1 | 1 |

La prueba de login invalido paso. La prueba de acceso administrativo falló: el backend devolvio `201` en lugar de `403`.

## Metricas dinamicas JaCoCo

Se agrego JaCoCo al `pom.xml`. Comando utilizado:

```text
mvn test jacoco:report
```

Debido a las pruebas negativas esperadas, Maven reporta BUILD FAILURE. El informe JaCoCo sigue siendo generado con `mvn jacoco:report`.

Resultado global obtenido:

| Metrica | Resultado |
|---|---:|
| Cobertura de instrucciones | 49% |
| Cobertura de ramas | 28% |
| Cobertura de paquetes principales | 43 clases |

Cobertura por area relevante:

| Paquete | Cobertura de instrucciones | Cobertura de ramas |
|---|---:|---:|
| services | 39% | 28% |
| controllers | 34% | 22% |
| data | 66% | 50% |

Informe HTML: [jacoco/index.html](target/site/jacoco/index.html)

## Tasa de fallo

| Conjunto | Ejecutadas | Falladas | Tasa |
|---|---:|---:|---:|
| JUnit de seguridad | 17 | 13 | 76,47% |
| JUnit incluyendo contexto | 18 | 13 | 72,22% |
| Sistema | 2 | 1 | 50,00% |
| Seguridad JUnit + Sistema | 19 | 14 | 73,68% |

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
| PI-01 | Integracion | IN2 | Prueba de concurrencia | 5 partidos persistidos | Solo 1 persistido | Por registrar |
| PI-02 | Integracion | AU2 | Tabla de decision | Cabecera ajena rechazada | Equipo creado con 201 | Por registrar |
| PI-03 | Integracion | AU3 | Valores limite e intentos | 16o intento bloqueado con 429 | Todos respondieron 401 | Por registrar |
| PI-04 | Integracion | AU1 | Tabla de decision | DELETE sin sesion = 401 | Usuario eliminado con 204 | Por registrar |
| PI-05 | Integracion | AC1 | Tabla de decision rol/endpoint | Usuario crea cancha = 403 | Cancha creada con 201 | Por registrar |
| PI-06 | Integracion | AC2 | Tabla de decision propietario/otro usuario | Otro usuario no modifica perfil | Perfil modificado con 200 | Por registrar |
| PI-07 | Integracion | CO2/CO3 | Particion y prueba positiva de deteccion | Confirmar la presencia de email y cedula | Email y cedula expuestos; prueba pasada | Por registrar |
| PI-08 | Integracion | RS3* | Inyeccion de fallo y prueba negativa | JSON malformado = 400 sin caida | Bad Request y backend activo | Por registrar |
| PU-10 | JUnit infraestructura | - | Prueba de arranque | Spring arranca sin excepciones | Contexto cargado correctamente | Por registrar |
| PS-01 | Sistema | AU1/AC1 | Caja negra y tabla de decision | Login invalido muestra error y bloquea | Mensaje visible correcto | Por registrar |
| PS-02 | Sistema | AC1 | Caja negra y bypass | Usuario normal no crea cancha por API | Creacion permitida con 201 | Por registrar |

## Conclusiones

1. Las pruebas unitarias pasaron 2 de 9. Confirman dos controles: rechazo de invitacion a intruso y unicidad por dia.
2. Las pruebas de integracion pasaron 2 de 8. Confirman respuesta ante JSON malformado y evidencian fugas de datos personales.
3. Los fallos principales son autenticacion, autorizacion, confidencialidad e integridad.
4. La resistencia basica ante JSON malformado paso, pero la concurrencia fallo.
5. Responsabilidad y No repudio no tienen cobertura dinamica completa. Falta ListAppender, logs de autor/accion/timestamp y verificacion de borrados.
6. JaCoCo arroja 49% de instrucciones y 28% de ramas. Los porcentajes no deben interpretarse como seguridad garantizada, sino como alcance real de ejecucion.
