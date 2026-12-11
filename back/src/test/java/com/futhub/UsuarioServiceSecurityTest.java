package com.futhub;

import com.futhub.data.JsonDataStore;
import com.futhub.dto.usuario.CreateUsuarioRequest;
import com.futhub.dto.usuario.UsuarioDTO;
import com.futhub.models.Usuario;
import com.futhub.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class UsuarioServiceSecurityTest {

    @Mock
    private JsonDataStore dataStore;

    @Test
    void registrarDebeHashearLaClaveAntesDeGuardarla() throws IOException {
        when(dataStore.getUsuarios()).thenReturn(new ArrayList<>());

        CreateUsuarioRequest request = validRequest();
        request.setClave("Secreto-123");

        UsuarioService service = new UsuarioService(dataStore);
        service.createUsuario(request);

        ArgumentCaptor<List<Usuario>> captor = ArgumentCaptor.forClass(List.class);
        verify(dataStore).saveUsuarios(captor.capture());

        Usuario guardado = captor.getValue().get(0);
        assertNotEquals("Secreto-123", guardado.getClave(), "CO1: la clave quedó almacenada en texto plano");
    }

    @Test
    void operacionesDeUsuarioDebenGenerarEventosDeAuditoria(CapturedOutput output) throws IOException {
        when(dataStore.getUsuarios()).thenReturn(new ArrayList<>());
        when(dataStore.deleteUsuarioById(anyString())).thenReturn(true);

        UsuarioService service = new UsuarioService(dataStore);
        CreateUsuarioRequest request = validRequest();
        UsuarioDTO creado = service.createUsuario(request);
        service.login(request.getEmail(), request.getClave());
        service.deleteUsuario(creado.getId());

        assertAll(
                () -> assertTrue(output.getAll().contains("AUDIT usuario registrado"),
                        "RE1: falta registrar el alta de usuario"),
                () -> assertTrue(output.getAll().contains("AUDIT login exitoso"),
                        "RE1: falta registrar el inicio de sesión"),
                () -> assertTrue(output.getAll().contains("AUDIT usuario eliminado"),
                        "RE1/RE2: falta registrar la eliminación de usuario")
        );
    }

    static Stream<Arguments> solicitudesInvalidas() {
        return Stream.of(
                Arguments.of(-1, "valida@example.com", "abc"),
                Arguments.of(0, "valida@example.com", "abc"),
                Arguments.of(18, "email-sin-arroba", "abc"),
                Arguments.of(18, "valida@example.com", ""),
                Arguments.of(18, "valida@example.com", null)
        );
    }

    @ParameterizedTest
    @MethodSource("solicitudesInvalidas")
    void registroDebeRechazarDatosInvalidos(Integer edad, String email, String clave) throws IOException {
        when(dataStore.getUsuarios()).thenReturn(new ArrayList<>());

        CreateUsuarioRequest request = validRequest();
        request.setEdad(edad);
        request.setEmail(email);
        request.setClave(clave);

        UsuarioService service = new UsuarioService(dataStore);
        assertThrows(IllegalArgumentException.class, () -> service.createUsuario(request),
                "IN1: el registro aceptó campos fuera de particiones válidas");
    }

    private CreateUsuarioRequest validRequest() {
        CreateUsuarioRequest request = new CreateUsuarioRequest();
        request.setNombreCompleto("Usuario Prueba");
        request.setEmail("usuario.prueba@example.com");
        request.setClave("ClaveSegura");
        request.setId_cedula("CED-001");
        request.setEdad(25);
        request.setPosicion(Usuario.Posicion.MEDIO);
        return request;
    }
}
