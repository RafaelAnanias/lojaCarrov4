package br.org.edu.ifrn.LojaCarro.controllers;

import br.org.edu.ifrn.LojaCarro.CarroException;
import br.org.edu.ifrn.LojaCarro.mensageria.EnviarLog;
import br.org.edu.ifrn.LojaCarro.model.Acao;
import br.org.edu.ifrn.LojaCarro.model.Cargo;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.Usuario;
import br.org.edu.ifrn.LojaCarro.services.CarroService;
import br.org.edu.ifrn.LojaCarro.services.LogAuditoriaService;
import br.org.edu.ifrn.LojaCarro.services.UsuarioClientService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarroControllerTest {

    @Mock
    private CarroService carroService;

    @Mock
    private UsuarioClientService usuarioClientService;

    @Mock
    private LogAuditoriaService logAuditoriaService;

    @InjectMocks
    private CarroController controller;

    @Test
    void deveCadastrarVeiculoComSucessoParaAdmin() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setCargo(Cargo.ADMIN);

        Carro salvo = new Carro();
        salvo.setId(10L);
        salvo.setMarca("Toyota");
        salvo.setModelo("Corolla");
        salvo.setAnoModelo(2024);
        salvo.setPreco(145000.0);

        String carroJson = "{\"marca\":\"Toyota\",\"modelo\":\"Corolla\",\"anoModelo\":2024,\"preco\":145000.0}";
        MockMultipartFile foto = new MockMultipartFile("foto", "corolla.jpg", "image/jpeg", "bytes".getBytes());

        when(usuarioClientService.buscarPorId(1L)).thenReturn(admin);
        when(carroService.save(any(Carro.class), any(MultipartFile.class))).thenReturn(salvo);

        try (MockedStatic<EnviarLog> enviarMock = mockStatic(EnviarLog.class)) {
            ResponseEntity<Carro> resposta = controller.salvarCarro(1L, carroJson, foto);

            assertEquals(HttpStatus.OK, resposta.getStatusCode());
            assertNotNull(resposta.getBody());
            assertEquals("Corolla", resposta.getBody().getModelo());
            verify(logAuditoriaService).registrar(admin, Acao.CADASTRO, "CARRO", 10L, "SUCESSO");
        }
    }

    @Test
    void naoDevePermitirCadastroDeVeiculoPorCliente() {
        Usuario cliente = new Usuario();
        cliente.setId(2L);
        cliente.setCargo(Cargo.CLIENTE);

        String carroJson = "{\"marca\":\"Honda\",\"modelo\":\"Civic\"}";
        MockMultipartFile foto = new MockMultipartFile("foto", "civic.jpg", "image/jpeg", "bytes".getBytes());

        when(usuarioClientService.buscarPorId(2L)).thenReturn(cliente);

        assertThrows(CarroException.class, () -> controller.salvarCarro(2L, carroJson, foto));
        verify(carroService, never()).save(any(), any());
        verify(logAuditoriaService).registrar(cliente, Acao.CADASTRO, "CARRO", null, "FALHA");
    }

    @Test
    void deveAtualizarVeiculoComSucesso() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setCargo(Cargo.ADMIN);

        Carro atualizado = new Carro();
        atualizado.setId(10L);
        atualizado.setMarca("Toyota");
        atualizado.setModelo("Corolla XEi");
        atualizado.setAnoModelo(2025);
        atualizado.setPreco(152000.0);

        String carroJson = "{\"marca\":\"Toyota\",\"modelo\":\"Corolla XEi\",\"anoModelo\":2025,\"preco\":152000.0}";

        when(usuarioClientService.buscarPorId(1L)).thenReturn(admin);
        when(carroService.update(eq(10L), any(Carro.class), isNull())).thenReturn(atualizado);

        try (MockedStatic<EnviarLog> enviarMock = mockStatic(EnviarLog.class)) {
            ResponseEntity<Carro> resposta = controller.atualizarCarro(10L, 1L, carroJson, null);

            assertEquals(HttpStatus.OK, resposta.getStatusCode());
            assertNotNull(resposta.getBody());
            assertEquals("Corolla XEi", resposta.getBody().getModelo());
            verify(logAuditoriaService).registrar(admin, Acao.ATUALIZACAO, "CARRO", 10L, "SUCESSO");
        }
    }

    @Test
    void deveBuscarVeiculoPorIdERetornarNotFoundQuandoInexistente() {
        Carro carro = new Carro();
        carro.setId(10L);
        carro.setModelo("Corolla");

        when(carroService.findById(10L)).thenReturn(Optional.of(carro));
        when(carroService.findById(99L)).thenReturn(Optional.empty());

        ResponseEntity<Carro> encontrado = controller.pesquisarCarroPorId(10L);
        assertEquals(HttpStatus.OK, encontrado.getStatusCode());
        assertEquals("Corolla", encontrado.getBody().getModelo());

        ResponseEntity<Carro> naoEncontrado = controller.pesquisarCarroPorId(99L);
        assertEquals(HttpStatus.NOT_FOUND, naoEncontrado.getStatusCode());
    }
}