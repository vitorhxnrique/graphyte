package view;

import bo.Coordenador;
import bo.PedidoBO;
import bo.TurmaBO;
import bo.UsuarioBO;
import bo.WorkerBO;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ServidorWeb {
    private final HttpServer servidor;

    public ServidorWeb(int porta, UsuarioBO usuarioBO, TurmaBO turmaBO, WorkerBO workerBO, PedidoBO pedidoBO,
                       Coordenador coordenador, RegistroDeEventos eventos) throws IOException {
        Sessoes sessoes = new Sessoes();
        ManipuladorSessao sessao = new ManipuladorSessao(sessoes, usuarioBO, pedidoBO);
        ManipuladorChat chat = new ManipuladorChat(sessoes, usuarioBO, pedidoBO, eventos);

        servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        servidor.createContext("/", new ManipuladorArquivos());
        servidor.createContext("/api/login", sessao);
        servidor.createContext("/api/logout", sessao);
        servidor.createContext("/api/eu", sessao);
        servidor.createContext("/api/perguntar", chat);
        servidor.createContext("/api/historico", chat);
        servidor.createContext("/api/painel", new ManipuladorPainel(sessoes, usuarioBO, coordenador, pedidoBO, eventos));
        servidor.createContext("/api/turmas", new ManipuladorTurmas(sessoes, usuarioBO, turmaBO));
        servidor.createContext("/api/usuarios", new ManipuladorUsuarios(sessoes, usuarioBO));
        servidor.createContext("/api/workers", new ManipuladorWorkers(sessoes, usuarioBO, workerBO));
    }

    public void iniciar() {
        servidor.start();
    }

    public void parar() {
        servidor.stop(1);
    }
}
