package com.futhub;

import com.futhub.data.JsonDataStore;
import com.futhub.dto.equipo.CreateEquipoRequest;
import com.futhub.dto.partido.CreatePartidoRequest;
import com.futhub.models.Equipo;
import com.futhub.models.Partido;
import com.futhub.services.EquipoService;
import com.futhub.services.PartidoService;
import com.futhub.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartidoAndEquipoSecurityTest {

    @Mock
    private JsonDataStore dataStore;

    @Test
    void partidoDebeRechazarCanchaEquipoOFechaInvalida() throws IOException {
        when(dataStore.getPartidos()).thenReturn(new ArrayList<>());

        PartidoService service = new PartidoService(dataStore);

        CreatePartidoRequest canchaInexistente = partidoRequest();
        canchaInexistente.setId_cancha("cancha-inexistente");
        assertThrows(IllegalArgumentException.class, () -> service.CrearPartido(canchaInexistente));

        CreatePartidoRequest equipoInexistente = partidoRequest();
        equipoInexistente.setId_equipo_1("equipo-inexistente");
        assertThrows(IllegalArgumentException.class, () -> service.CrearPartido(equipoInexistente));

        CreatePartidoRequest fechaPasada = partidoRequest();
        fechaPasada.setFecha(LocalDateTime.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.CrearPartido(fechaPasada));
    }

    @Test
    void partidoDebeAplicarUnicidadPorDia() throws IOException {
        Partido existente = new Partido();
        existente.setId("existente");
        existente.setId_cancha("cancha-1");
        existente.setFecha(LocalDateTime.now().plusDays(5).withHour(10));
        when(dataStore.getPartidos()).thenReturn(new ArrayList<>(List.of(existente)));

        PartidoService service = new PartidoService(dataStore);
        CreatePartidoRequest request = partidoRequest();
        request.setId_cancha("cancha-1");
        request.setFecha(existente.getFecha().withHour(20));

        assertThrows(IllegalArgumentException.class, () -> service.CrearPartido(request),
                "IN2: permitió dos reservas en la misma cancha y día");
    }

    @Test
    void invitacionDebeRechazarUsuarioQueNoEsCapitanNiDestinatario() throws IOException {
        Equipo equipo = new Equipo();
        equipo.setId("equipo-1");
        equipo.setNombre("Equipo Uno");
        equipo.setId_creador("capitan");
        equipo.setMiembrosIds(new ArrayList<>(List.of("capitan", "miembro")));
        when(dataStore.getEquipos()).thenReturn(new ArrayList<>(List.of(equipo)));

        UsuarioService usuarioService = new UsuarioService(dataStore);
        EquipoService service = new EquipoService(dataStore, usuarioService);
        assertThrows(RuntimeException.class,
                () -> service.invitarUsuario("equipo-1", "destinatario@example.com", "intruso"),
                "AC2: se permitió modificar la invitación a un usuario ajeno");
    }

    private CreatePartidoRequest partidoRequest() {
        CreatePartidoRequest request = new CreatePartidoRequest();
        request.setFecha(LocalDateTime.now().plusDays(7).withHour(18).withMinute(0));
        request.setId_cancha("cancha-1");
        request.setId_equipo_1("equipo-1");
        request.setId_equipo_2("equipo-2");
        request.setId_creador("usuario-1");
        return request;
    }
}
