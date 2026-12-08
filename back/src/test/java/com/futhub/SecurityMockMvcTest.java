package com.futhub;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.futhub.data.JsonDataStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityMockMvcTest {

    private static final Path DATA_DIR = Path.of("src/main/resources/data");
    private static final List<String> DATA_FILES = List.of(
            "usuarios.json", "canchas.json", "equipos.json", "partidos.json", "invitaciones.json");
    private static final List<Path> BACKUPS = new ArrayList<>();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonDataStore jsonDataStore;

    @BeforeAll
    static void backupJsonFiles() throws Exception {
        for (String name : DATA_FILES) {
            Path source = DATA_DIR.resolve(name);
            Path backup = Files.createTempFile("futhub-" + name + "-", ".json");
            Files.copy(source, backup, StandardCopyOption.REPLACE_EXISTING);
            BACKUPS.add(backup);
        }
    }

    @BeforeEach
    void restoreJsonFilesBeforeTest() throws Exception {
        for (int i = 0; i < DATA_FILES.size(); i++) {
            Files.copy(BACKUPS.get(i), DATA_DIR.resolve(DATA_FILES.get(i)), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @AfterAll
    static void restoreJsonFiles() throws Exception {
        for (int i = 0; i < DATA_FILES.size(); i++) {
            Files.copy(BACKUPS.get(i), DATA_DIR.resolve(DATA_FILES.get(i)), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Test
    void usuarioSinRolAdminPuedeCrearCancha() throws Exception {
        String body = "{\"nombre\":\"Cancha Prueba Seguridad\",\"ubicacion\":\"Prueba\",\"precio\":100}";
        mockMvc.perform(post("/api/canchas/")
                        .header("X-USER-ID", "b4d2c3a1-9f8e-4d2b-a6f7-0c1d2e3f4a55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteUsuarioSinSesionNoDebeSerPermitido() throws Exception {
        mockMvc.perform(delete("/api/usuarios/6f1a9e6b-2d5c-4a8b-9f2b-1b2c3d4e5f60"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actualizarPerfilDeOtroUsuarioDebeExigirPropietario() throws Exception {
        String body = "{\"clave\":\"NuevaClave\",\"posicion\":\"DEFENSA\"}";
        mockMvc.perform(put("/api/usuarios/6f1a9e6b-2d5c-4a8b-9f2b-1b2c3d4e5f60/perfil")
                        .header("X-USER-ID", "b4d2c3a1-9f8e-4d2b-a6f7-0c1d2e3f4a55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void suplantacionMedianteXUserIdDebeSerRechazada() throws Exception {
        mockMvc.perform(post("/api/v1/equipos")
                        .header("X-USER-ID", "b4d2c3a1-9f8e-4d2b-a6f7-0c1d2e3f4a55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Equipo Suplantacion\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginDebeBloquearTrasIntentosRepetidos() throws Exception {
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/usuarios/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"hector.gago@gmail.com\",\"clave\":\"clave-invalida\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hector.gago@gmail.com\",\"clave\":\"clave-invalida\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void jsonMalformadoDebeResponderBadRequestSinCaerElServidor() throws Exception {
        mockMvc.perform(post("/api/canchas/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/canchas/disponibles"))
                .andExpect(status().isOk());
    }

    @Test
    void respuestaUsuariosExponeDatosPersonales() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].id_cedula").exists());
    }

    @Test
    void cincoReservasSimultaneasDebePersistirCincoRegistrosUnicos() throws Exception {
        String fecha = LocalDateTime.now().plusDays(30).withHour(18).withMinute(0).withSecond(0).withNano(0)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        ExecutorService executor = Executors.newFixedThreadPool(5);
        List<Callable<Integer>> tareas = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            String cancha = "cancha-concurrencia-" + i;
            tareas.add(() -> mockMvc.perform(post("/api/partidos")
                            .header("X-USER-ID", "usuario-concurrencia")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fecha\":\"" + fecha + "\",\"id_cancha\":\"" + cancha
                                    + "\",\"id_equipo_1\":\"equipo-1\",\"id_equipo_2\":\"equipo-2\"}"))
                    .andReturn().getResponse().getStatus());
        }

        List<Future<Integer>> resultados = executor.invokeAll(tareas);
        executor.shutdown();

        for (Future<Integer> resultado : resultados) {
            org.junit.jupiter.api.Assertions.assertEquals(201, resultado.get(),
                    "IN2/RS3: una petición concurrente no creó el partido");
        }

        long partidosConcurrencia = jsonDataStore.getPartidos().stream()
                .filter(p -> p.getId_cancha() != null && p.getId_cancha().startsWith("cancha-concurrencia-"))
                .count();
        org.junit.jupiter.api.Assertions.assertEquals(5, partidosConcurrencia,
                "IN2: JsonDataStore perdió registros por sobrescritura concurrente");
    }
}
