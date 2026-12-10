package view;

import bo.ConversaBO;
import bo.PedidoBO;
import bo.UsuarioBO;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ServidorWeb {
    private final HttpServer servidor;

    public ServidorWeb(int porta, UsuarioBO usuarioBO, PedidoBO pedidoBO, ConversaBO conversaBO,
                       RegistroDeEventos eventos) throws IOException {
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
        servidor.createContext(ManipuladorConversas.ROTA,
                new ManipuladorConversas(sessoes, usuarioBO, conversaBO));
    }

    public void iniciar() {
        servidor.start();
    }

    public void parar() {
        servidor.stop(1);
    }
}
